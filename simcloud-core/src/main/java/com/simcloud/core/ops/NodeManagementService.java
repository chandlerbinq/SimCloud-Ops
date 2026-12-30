package com.simcloud.core.ops;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simcloud.common.enums.NodeStatus;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.NodeCreateRequest;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.mapper.ClusterNodeMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NodeManagementService {

    private final ClusterNodeMapper nodeMapper;

    public NodeManagementService(ClusterNodeMapper nodeMapper) {
        this.nodeMapper = nodeMapper;
    }

    public List<ClusterNode> listAll() {
        return nodeMapper.selectList(new LambdaQueryWrapper<ClusterNode>().orderByAsc(ClusterNode::getId));
    }

    public ClusterNode getRequired(Long id) {
        ClusterNode node = nodeMapper.selectById(id);
        if (node == null) {
            throw new BusinessException(404, "节点不存在: id=" + id);
        }
        return node;
    }

    public ClusterNode create(NodeCreateRequest req) {
        Long exists = nodeMapper.selectCount(new LambdaQueryWrapper<ClusterNode>()
                .eq(ClusterNode::getName, req.name()));
        if (exists != null && exists > 0) {
            throw new BusinessException("节点名称已存在: " + req.name());
        }

        ClusterNode node = new ClusterNode();
        node.setName(req.name().trim());
        node.setHost(req.host().trim());
        node.setSshPort(req.sshPort() == null ? 22 : req.sshPort());
        node.setSshUser(req.sshUser().trim());
        node.setAuthMode(req.authMode() == null || req.authMode().isBlank() ? "MOCK" : req.authMode().toUpperCase());
        node.setNodeType(req.nodeType());
        node.setOsInfo(req.osInfo());
        node.setDesktopPort(req.desktopPort());
        node.setDesktopProtocol(req.desktopProtocol());
        node.setStatus(NodeStatus.UNKNOWN);
        LocalDateTime now = LocalDateTime.now();
        node.setCreatedAt(now);
        node.setUpdatedAt(now);
        nodeMapper.insert(node);
        return node;
    }

    public void delete(Long id) {
        getRequired(id);
        nodeMapper.deleteById(id);
    }
}
