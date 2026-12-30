package com.simcloud.core.policy;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;
import org.springframework.stereotype.Component;

/**
 * 责任链兜底关：所有写操作 / 服务重启 / 剧本下发全部挂起为 PENDING，等待人工审批后才可执行。
 */
@Component
public class WriteOperationApprovalHandler implements PolicyRuleHandler {

    @Override
    public int order() {
        return 100;
    }

    @Override
    public PolicyDecision evaluate(PolicyCheckRequest request) {
        return PolicyDecision.decide(
                RiskLevel.HIGH,
                ApprovalStatus.PENDING,
                "涉及远端节点变更或写操作，已挂起等待运维/研发人员审批确认"
        );
    }
}
