package com.simcloud.core.cae;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.AppTemplateSaveRequest;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.dto.ScriptPreviewResult;
import com.simcloud.core.entity.CaeAppTemplate;
import com.simcloud.core.mapper.CaeAppTemplateMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 声明式 CAE 应用集成引擎：
 * 1. YAML Schema 解析（替代老旧硬编码 XML）
 * 2. 强参数校验 + 跨字段约束规则（如 MEMARC in [SMP, DMP] => NCPU >= 2）
 * 3. Shell 命令注入防护（阻断 ; | & ` $() 等恶意元字符）
 * 4. 按选定版本渲染环境隔离启动脚本（告别多版本 LD_LIBRARY_PATH 混拼污染）
 */
@Service
public class AppTemplateEngineService {

    private static final Pattern DANGEROUS_SHELL_PATTERN = Pattern.compile("[;&|`$<>]|\\$\\(|\\r|\\n");
    private static final Pattern IN_CONDITION_PATTERN = Pattern.compile("^(\\w+)\\s+in\\s+\\[(.+)]$");
    private static final Pattern GE_REQUIRE_PATTERN = Pattern.compile("^(\\w+)\\s*>=\\s*(\\d+)$");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Z0-9_]+)}");

    private final CaeAppTemplateMapper templateMapper;
    private final YAMLMapper yamlMapper = new YAMLMapper();

    public AppTemplateEngineService(CaeAppTemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }

    public List<CaeAppTemplate> listAll() {
        return templateMapper.selectList(new LambdaQueryWrapper<CaeAppTemplate>()
                .orderByAsc(CaeAppTemplate::getId));
    }

    public CaeAppTemplate getByAppCode(String appCode) {
        CaeAppTemplate tpl = templateMapper.selectOne(new LambdaQueryWrapper<CaeAppTemplate>()
                .eq(CaeAppTemplate::getAppCode, appCode));
        if (tpl == null) {
            throw new BusinessException(404, "未找到 CAE 应用模板: " + appCode);
        }
        return tpl;
    }

    public CaeAppTemplate saveOrUpdate(AppTemplateSaveRequest request) {
        // 保存前先校验 YAML 格式合法性
        parseDescriptorFromYaml(request.schemaYaml());

        CaeAppTemplate existing = templateMapper.selectOne(new LambdaQueryWrapper<CaeAppTemplate>()
                .eq(CaeAppTemplate::getAppCode, request.appCode()));
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            CaeAppTemplate tpl = new CaeAppTemplate();
            tpl.setAppCode(request.appCode().trim());
            tpl.setAppName(request.appName().trim());
            tpl.setCategory(request.category().trim());
            tpl.setSchedulerType(request.schedulerType());
            tpl.setSchemaYaml(request.schemaYaml());
            tpl.setScriptTemplate(request.scriptTemplate());
            tpl.setEnabled(request.enabled() == null || request.enabled());
            tpl.setCreatedAt(now);
            tpl.setUpdatedAt(now);
            templateMapper.insert(tpl);
            return tpl;
        }
        existing.setAppName(request.appName().trim());
        existing.setCategory(request.category().trim());
        existing.setSchedulerType(request.schedulerType());
        existing.setSchemaYaml(request.schemaYaml());
        existing.setScriptTemplate(request.scriptTemplate());
        if (request.enabled() != null) {
            existing.setEnabled(request.enabled());
        }
        existing.setUpdatedAt(now);
        templateMapper.updateById(existing);
        return existing;
    }

    public void deleteByAppCode(String appCode) {
        CaeAppTemplate tpl = getByAppCode(appCode);
        templateMapper.deleteById(tpl.getId());
    }

    public AppSchemaDescriptor parseDescriptor(CaeAppTemplate template) {
        return parseDescriptorFromYaml(template.getSchemaYaml());
    }

    public AppSchemaDescriptor parseDescriptorFromYaml(String yaml) {
        try {
            AppSchemaDescriptor descriptor = yamlMapper.readValue(yaml, AppSchemaDescriptor.class);
            if (descriptor == null || descriptor.getParameters() == null) {
                throw new BusinessException("YAML 模板缺少 parameters 定义");
            }
            return descriptor;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("YAML 表单描述解析失败: " + ex.getMessage());
        }
    }

    /**
     * 参数归一化 + 必填/选项/防注入/跨字段规则校验 + 环境隔离脚本渲染
     */
    public ScriptPreviewResult validateAndRender(JobSubmitRequest request) {
        CaeAppTemplate template = getByAppCode(request.appCode());
        if (Boolean.FALSE.equals(template.getEnabled())) {
            throw new BusinessException("该应用模板已停用: " + request.appCode());
        }

        AppSchemaDescriptor descriptor = parseDescriptor(template);
        if (descriptor.getVersions() != null && !descriptor.getVersions().isEmpty()
                && !descriptor.getVersions().contains(request.appVersion())) {
            throw new BusinessException("不支持的软件版本: " + request.appVersion()
                    + "，可选版本: " + descriptor.getVersions());
        }

        Map<String, String> inputParams = request.params() == null ? Map.of() : request.params();
        Map<String, String> resolved = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();

        for (AppSchemaDescriptor.ParameterDef def : descriptor.getParameters()) {
            String raw = inputParams.get(def.getId());
            String value = (raw == null || raw.isBlank()) ? def.getDefaultValue() : raw.trim();
            if (def.isRequired() && (value == null || value.isBlank())) {
                throw new BusinessException("必填参数缺失: " + def.getLabel() + " (" + def.getId() + ")");
            }
            if (value == null) {
                value = "";
            }
            // 防 Shell 命令注入检查
            if (DANGEROUS_SHELL_PATTERN.matcher(value).find()) {
                throw new BusinessException("参数 " + def.getId() + " 包含非法 Shell 特殊字符，已拦截防注入");
            }
            // 下拉选项白名单校验
            if ("select".equalsIgnoreCase(def.getType()) && def.getOptions() != null && !def.getOptions().isEmpty()) {
                if (!value.isBlank() && !def.getOptions().contains(value)) {
                    throw new BusinessException("参数 " + def.getId() + " 值 '" + value + "' 不在允许选项 " + def.getOptions() + " 内");
                }
            }
            resolved.put(def.getId(), value);
        }

        // 执行声明式跨字段约束规则（例如 MEMARC in [SMP, DMP] => NCPU >= 2）
        if (descriptor.getRules() != null) {
            for (AppSchemaDescriptor.ConstraintRule rule : descriptor.getRules()) {
                evaluateRule(rule, resolved);
            }
        }

        // 注入派生运行变量（版本、求解命令、交互式图形开关）
        resolved.put("VERSION", request.appVersion());
        boolean console = Boolean.TRUE.equals(request.consoleSupport());
        String memArch = resolved.getOrDefault("MEMARC", "Sequential");
        String ncpu = resolved.getOrDefault("NCPU", "1");
        String solverCmd = buildSolverCommand(template.getAppCode(), memArch, ncpu, console);
        resolved.put("SOLVER_CMD", solverCmd);

        StringBuilder scriptBuilder = new StringBuilder();
        if (console) {
            scriptBuilder.append("# Interactive GUI mode enabled (DISPLAY injected dynamically)\n");
            scriptBuilder.append("export DISPLAY=\"${VNC_DISPLAY:-:1.0}\"\n");
            warnings.add("已开启交互式图形模式（consoleSupport=true），需确保目标计算节点已启用图形/VNC 会话");
        }
        scriptBuilder.append(renderTemplate(template.getScriptTemplate(), resolved));

        String rendered = scriptBuilder.toString();
        if (rendered.contains("LD_LIBRARY_PATH_V")) {
            warnings.add("检测到多版本 LD_LIBRARY_PATH 拼接模式，建议严格隔离单版本运行环境");
        }

        String jobName = resolved.getOrDefault("JOB_NAME", template.getAppCode() + "_job");
        String queue = resolved.getOrDefault("QUEUE", "normal");
        String schedulerCmd = switch (template.getSchedulerType()) {
            case SLURM -> String.format("sbatch --job-name=%s --partition=%s --ntasks=%s submit.sh", jobName, queue, ncpu);
            case MOCK_LSF -> String.format("jsubmit -J %s -q %s -n %s %s submit.sh",
                    jobName, queue, ncpu, "SMP".equalsIgnoreCase(memArch) ? "-R span[hosts=1]" : "");
        };

        return new ScriptPreviewResult(
                true,
                template.getAppCode(),
                request.appVersion(),
                template.getSchedulerType(),
                resolved,
                rendered,
                schedulerCmd.replaceAll("\\s+", " ").trim(),
                warnings
        );
    }

    private void evaluateRule(AppSchemaDescriptor.ConstraintRule rule, Map<String, String> resolved) {
        if (rule.getCondition() == null || rule.getRequire() == null) {
            return;
        }
        Matcher condMatcher = IN_CONDITION_PATTERN.matcher(rule.getCondition().trim());
        if (condMatcher.matches()) {
            String field = condMatcher.group(1);
            String[] allowed = condMatcher.group(2).split(",");
            String actual = resolved.getOrDefault(field, "");
            boolean matched = false;
            for (String item : allowed) {
                if (item.trim().equalsIgnoreCase(actual)) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return;
            }
        }

        Matcher reqMatcher = GE_REQUIRE_PATTERN.matcher(rule.getRequire().trim());
        if (reqMatcher.matches()) {
            String targetField = reqMatcher.group(1);
            int minValue = Integer.parseInt(reqMatcher.group(2));
            int actualNum;
            try {
                actualNum = Integer.parseInt(resolved.getOrDefault(targetField, "0"));
            } catch (NumberFormatException ex) {
                actualNum = 0;
            }
            if (actualNum < minValue) {
                String msg = (rule.getMessage() != null && !rule.getMessage().isBlank())
                        ? rule.getMessage()
                        : ("不满足约束条件: " + rule.getRequire());
                throw new BusinessException(msg);
            }
        }
    }

    private String buildSolverCommand(String appCode, String memArch, String ncpu, boolean console) {
        if ("openfoam-cfd".equalsIgnoreCase(appCode)) {
            if ("DMP".equalsIgnoreCase(memArch)) {
                return "mpirun -np " + ncpu + " simpleFoam -parallel";
            }
            return "simpleFoam";
        }
        if ("calculix-fem".equalsIgnoreCase(appCode)) {
            return "OMP_NUM_THREADS=" + ncpu + " ccx -i model";
        }
        return console ? (appCode + " -g") : (appCode + " -np " + ncpu);
    }

    private String renderTemplate(String template, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String replacement = values.getOrDefault(key, "");
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
