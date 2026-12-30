package com.simcloud.core.policy;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 责任链第 1 关：毁灭性命令硬拦截（rm -rf /、mkfs、shutdown 等直接拒绝，不允许审批放行）。
 */
@Component
public class DangerousCommandBlockHandler implements PolicyRuleHandler {

    private static final List<Pattern> FORBIDDEN_PATTERNS = List.of(
            Pattern.compile("rm\\s+-rf\\s+/(?:\\s|$|\\*)"),
            Pattern.compile("\\bmkfs\\b"),
            Pattern.compile("\\bshutdown\\b|\\breboot\\b|\\bpoweroff\\b"),
            Pattern.compile("\\bdd\\s+if="),
            Pattern.compile(":\\(\\)\\s*\\{")
    );

    @Override
    public int order() {
        return 10;
    }

    @Override
    public PolicyDecision evaluate(PolicyCheckRequest request) {
        String cmd = request.commandPreview() == null ? "" : request.commandPreview();
        for (Pattern pattern : FORBIDDEN_PATTERNS) {
            if (pattern.matcher(cmd).find()) {
                return PolicyDecision.decide(
                        RiskLevel.CRITICAL,
                        ApprovalStatus.REJECTED,
                        "命中高危毁灭性命令黑名单，已由安全策略网关强制阻断"
                );
            }
        }
        return PolicyDecision.pass();
    }
}
