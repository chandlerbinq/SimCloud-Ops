package com.simcloud.core.scheduler;

import com.simcloud.common.enums.SchedulerType;
import com.simcloud.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class SchedulerAdapterRouter {

    private final Map<SchedulerType, ClusterSchedulerAdapter> adapterMap = new EnumMap<>(SchedulerType.class);

    public SchedulerAdapterRouter(List<ClusterSchedulerAdapter> adapters) {
        for (ClusterSchedulerAdapter adapter : adapters) {
            adapterMap.put(adapter.supportedType(), adapter);
        }
    }

    public ClusterSchedulerAdapter resolve(SchedulerType type) {
        ClusterSchedulerAdapter adapter = adapterMap.get(type);
        if (adapter == null) {
            throw new BusinessException("未找到对应的集群调度器适配器: " + type);
        }
        return adapter;
    }
}
