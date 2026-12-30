package com.simcloud.core.policy;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 责任链第 2 关：只读观测工具白名单自动放行（巡检、查日志、查知识库无需打扰人工）。
 */
@Component
public class ReadOnlyToolAllowHandler implements PolicyRuleHandler {

    private static final Set<String> READ_ONLY_TOOLS = Set.of(
            "list_nodes",
            "inspect_node",
            "get_job_logs",
            "search_sop"
    );

    @Override
    public int order() {
        return 20;
    }

    @Override
    public PolicyDecision evaluate(PolicyCheckRequest request) {
        if (request.toolName() != null && READ_ONLY_TOOLS.contains(request.toolName().trim())) {
            return PolicyDecision.decide(
                    RiskLevel.LOW,
                    ApprovalStatus.AUTO_APPROVED,
                    "只读诊断工具，策略网关自动放行"
            );
        }
        return PolicyDecision.pass();
    }
}
