package com.simcloud.core.remote;

import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;

public interface RemoteCommandExecutor {

    boolean supports(String authMode);

    CommandExecResult execute(ClusterNode node, String credential, String command, int timeoutSeconds);

    boolean testTcpPort(ClusterNode node, int port, int timeoutMillis);
}
