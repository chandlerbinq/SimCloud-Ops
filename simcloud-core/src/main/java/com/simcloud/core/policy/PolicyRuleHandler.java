package com.simcloud.core.policy;

/**
 * 责任链节点接口：用于高危运维操作拦截与分级审批策略判定。
 */
public interface PolicyRuleHandler {

    int order();

    PolicyDecision evaluate(PolicyCheckRequest request);
}
