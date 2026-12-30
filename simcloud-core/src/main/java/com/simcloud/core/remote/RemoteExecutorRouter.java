package com.simcloud.core.remote;

import com.simcloud.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RemoteExecutorRouter {

    private final List<RemoteCommandExecutor> executors;

    public RemoteExecutorRouter(List<RemoteCommandExecutor> executors) {
        this.executors = executors;
    }

    public RemoteCommandExecutor resolve(String authMode) {
        return executors.stream()
                .filter(e -> e.supports(authMode))
                .findFirst()
                .orElseThrow(() -> new BusinessException("不支持的节点认证方式: " + authMode));
    }
}
