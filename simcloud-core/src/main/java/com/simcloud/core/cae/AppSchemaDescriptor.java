package com.simcloud.core.cae;

import java.util.List;

/**
 * 声明式 CAE 应用表单描述模型（对应 cae_app_template.schema_yaml）
 * 替代传统冗长 XML，前端据此动态渲染表单，后端据此做强类型与跨字段规则校验。
 */
public class AppSchemaDescriptor {

    private String appCode;
    private List<String> versions;
    private List<ParameterDef> parameters;
    private List<ConstraintRule> rules;

    public String getAppCode() { return appCode; }
    public void setAppCode(String appCode) { this.appCode = appCode; }
    public List<String> getVersions() { return versions; }
    public void setVersions(List<String> versions) { this.versions = versions; }
    public List<ParameterDef> getParameters() { return parameters; }
    public void setParameters(List<ParameterDef> parameters) { this.parameters = parameters; }
    public List<ConstraintRule> getRules() { return rules; }
    public void setRules(List<ConstraintRule> rules) { this.rules = rules; }

    public static class ParameterDef {
        private String id;
        private String label;
        private String type;
        private boolean required;
        private List<String> options;
        private String defaultValue;
        private String helpText;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }
        public List<String> getOptions() { return options; }
        public void setOptions(List<String> options) { this.options = options; }
        public String getDefaultValue() { return defaultValue; }
        public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }
        public String getHelpText() { return helpText; }
        public void setHelpText(String helpText) { this.helpText = helpText; }
    }

    public static class ConstraintRule {
        private String condition;
        private String require;
        private String message;

        public String getCondition() { return condition; }
        public void setCondition(String condition) { this.condition = condition; }
        public String getRequire() { return require; }
        public void setRequire(String require) { this.require = require; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}
