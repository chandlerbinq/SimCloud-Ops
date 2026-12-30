-- 演示初始化数据（使用 MERGE/INSERT 兼容 H2 与 PostgreSQL 幂等启动）
INSERT INTO cluster_node (name, host, ssh_port, ssh_user, auth_mode, node_type, os_info, desktop_port, desktop_protocol, status, cpu_usage, mem_usage, disk_usage, gpu_summary)
SELECT 'ubuntu-vm-01', '192.0.2.101', 22, 'ubuntu', 'MOCK', 'COMPUTE', 'Ubuntu 26.04 LTS (2C8G)', 3389, 'RDP', 'ONLINE', 18.5, 34.2, 41.0, 'CPU-Only (Dev VM)'
WHERE NOT EXISTS (SELECT 1 FROM cluster_node WHERE name = 'ubuntu-vm-01');

INSERT INTO cluster_node (name, host, ssh_port, ssh_user, auth_mode, node_type, os_info, desktop_port, desktop_protocol, status, cpu_usage, mem_usage, disk_usage, gpu_summary)
SELECT 'viz-desktop-01', '192.0.2.102', 22, 'ubuntu', 'MOCK', 'DESKTOP', 'Ubuntu 26.04 XFCE + xrdp', 3389, 'RDP', 'ONLINE', 25.0, 48.0, 52.5, 'NVIDIA vGPU T4-4Q (Simulated)'
WHERE NOT EXISTS (SELECT 1 FROM cluster_node WHERE name = 'viz-desktop-01');

INSERT INTO cluster_node (name, host, ssh_port, ssh_user, auth_mode, node_type, os_info, desktop_port, desktop_protocol, status, cpu_usage, mem_usage, disk_usage, gpu_summary)
SELECT 'license-srv-01', '192.0.2.103', 22, 'ubuntu', 'MOCK', 'LICENSE', 'Ubuntu 26.04 License Host', NULL, NULL, 'ONLINE', 6.2, 19.8, 22.0, 'None'
WHERE NOT EXISTS (SELECT 1 FROM cluster_node WHERE name = 'license-srv-01');

INSERT INTO cae_app_template (app_code, app_name, category, scheduler_type, schema_yaml, script_template, enabled)
SELECT 'openfoam-cfd',
       'OpenFOAM CFD Solver',
       'CFD',
       'MOCK_LSF',
       'appCode: openfoam-cfd
versions:
  - "v2312"
  - "v2406"
parameters:
  - id: JOB_NAME
    label: 作业名称
    type: text
    required: true
    defaultValue: cavity_demo
  - id: NCPU
    label: 核数
    type: select
    options: ["1", "2", "4", "8"]
    defaultValue: "2"
  - id: MEMARC
    label: 并行架构
    type: select
    options: ["Sequential", "SMP", "DMP"]
    defaultValue: "DMP"
  - id: QUEUE
    label: 计算队列
    type: select
    options: ["normal", "cfd", "gpu"]
    defaultValue: "cfd"
  - id: CASE_DIR
    label: 算例目录
    type: file
    required: true
    defaultValue: /hpcdata/cases/cavity
rules:
  - condition: "MEMARC in [SMP, DMP]"
    require: "NCPU >= 2"
    message: "SMP/DMP 并行模式要求核数至少为 2"',
       '#!/usr/bin/env bash
set -euo pipefail
# Isolated environment for OpenFOAM ${VERSION} (no cross-version LD_LIBRARY_PATH pollution)
source "/opt/openfoam/${VERSION}/etc/bashrc"
cd "${CASE_DIR}"
echo "[SimCloud-Ops] Launching ${JOB_NAME} with ${MEMARC} (${NCPU} cores) on queue ${QUEUE}"
${SOLVER_CMD} > "${JOB_NAME}.out" 2>&1',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM cae_app_template WHERE app_code = 'openfoam-cfd');

INSERT INTO sop_knowledge (title, category, tags, content)
SELECT 'Linux 云桌面 RDP 连接黑屏或闪退排查 SOP',
       'RDP',
       'xrdp,黑屏,RDP,云桌面,session',
       '1. 检查目标节点 xrdp 与 xrdp-sesman 服务状态：systemctl status xrdp xrdp-sesman。
2. 排查同一账号是否已在本地图形终端登录导致 Xorg 会话冲突，必要时清理残留会话。
3. 检查 ~/.xsession 文件与桌面环境（xfce4-session）是否匹配，确认 3389 端口未被防火墙拦截。
4. 检查磁盘可用空间（df -h），根分区满 100% 时 Xauthority 无法写入会直接导致连接闪退。'
WHERE NOT EXISTS (SELECT 1 FROM sop_knowledge WHERE title = 'Linux 云桌面 RDP 连接黑屏或闪退排查 SOP');

INSERT INTO sop_knowledge (title, category, tags, content)
SELECT 'CAE 分布式并行作业（DMP/MPI）启动失败与动态库冲突排查 SOP',
       'MPI',
       'DMP,MPI,LD_LIBRARY_PATH,核数,并行计算',
       '1. 确认 DMP 模式下申请核数 NCPU >= 2，且节点间 SSH 免密与主机名解析正常。
2. 禁止在启动脚本中同时拼接多个版本的 LD_LIBRARY_PATH，应按所选软件版本严格隔离加载对应版本 MPI 库。
3. 使用 ldd 检查求解器二进制是否缺少 libmpi.so 等依赖，检查作业输出日志 .out 中是否出现 hostfile 或许可不足报错。'
WHERE NOT EXISTS (SELECT 1 FROM sop_knowledge WHERE title = 'CAE 分布式并行作业（DMP/MPI）启动失败与动态库冲突排查 SOP');

INSERT INTO sop_knowledge (title, category, tags, content)
SELECT '仿真软件浮动许可证（License）连接超时与排队排查 SOP',
       'LICENSE',
       'License,FlexNet,端口,超时,lmstat',
       '1. 使用 nc -zv <license_host> <port> 验证计算节点到许可服务器的 TCP 端口连通性。
2. 检查环境变量（如 LM_LICENSE_FILE）格式是否为 port@host 且无多余空格。
3. 通过许可监控命令排查对应功能模块是否已被其他作业占满，或存在僵尸进程长期未归还许可。'
WHERE NOT EXISTS (SELECT 1 FROM sop_knowledge WHERE title = '仿真软件浮动许可证（License）连接超时与排队排查 SOP');
