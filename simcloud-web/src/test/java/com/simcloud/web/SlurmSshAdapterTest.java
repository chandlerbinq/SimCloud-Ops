package com.simcloud.web;

import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.entity.SimJob;
import com.simcloud.core.remote.RemoteCommandExecutor;
import com.simcloud.core.remote.RemoteExecutorRouter;
import com.simcloud.core.scheduler.SlurmSchedulerAdapter;
import com.simcloud.core.scheduler.SchedulerSubmitResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SlurmSshAdapterTest {

    static class FakeExecutor implements RemoteCommandExecutor {
        final Deque<CommandExecResult> queue = new ArrayDeque<>();
        final List<String> commands = new ArrayList<>();
        ClusterNode lastNode;
        String lastCredential;

        @Override
        public boolean supports(String authMode) {
            return "PRIVATE_KEY".equals(authMode);
        }

        @Override
        public CommandExecResult execute(ClusterNode node, String credential, String command, int timeoutSeconds) {
            lastNode = node;
            lastCredential = credential;
            commands.add(command);
            CommandExecResult next = queue.poll();
            return next == null ? new CommandExecResult(true, 0, "", "", 1, false) : next;
        }

        @Override
        public boolean testTcpPort(ClusterNode node, int port, int timeoutMillis) {
            return true;
        }
    }

    private SlurmSchedulerAdapter adapter(FakeExecutor executor) {
        RemoteExecutorRouter router = new RemoteExecutorRouter(List.of(executor));
        return new SlurmSchedulerAdapter("ssh", "instabox.example.com", 2222, "root", "C:/keys/id_ed25519",
                "batch", "/data/slurm-smoke", 30, router);
    }

    private SimJob job() {
        SimJob job = new SimJob();
        job.setId(7L);
        job.setJobKey("slurm-test-1");
        job.setJobName("ansys-mock");
        job.setAppCode("calculix-fem");
        job.setAppVersion("2.21");
        job.setSchedulerType(SchedulerType.SLURM);
        job.setQueueName("batch");
        job.setNcpu(2);
        job.setStatus(JobStatus.PENDING);
        job.setWorkDir("/data/slurm-smoke");
        job.setLogPath("/data/slurm-smoke/ansys-mock.out");
        job.setRenderedScript("#!/bin/bash\necho hello\n");
        return job;
    }

    @Test
    void shouldSubmitThroughSshAndParseParsableJobId() {
        FakeExecutor executor = new FakeExecutor();
        executor.queue.add(new CommandExecResult(true, 0, "25;practice\n", "", 20, false));
        SlurmSchedulerAdapter adapter = adapter(executor);

        SimJob job = job();
        SchedulerSubmitResult result = adapter.submit(job);

        assertThat(result.externalJobId()).isEqualTo("25");
        assertThat(result.initialStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(executor.lastNode.getHost()).isEqualTo("instabox.example.com");
        assertThat(executor.lastNode.getSshPort()).isEqualTo(2222);
        assertThat(executor.lastNode.getSshUser()).isEqualTo("root");
        assertThat(executor.lastCredential).isEqualTo("C:/keys/id_ed25519");
        assertThat(executor.commands.get(0))
                .contains("sbatch --parsable --job-name='ansys-mock'")
                .contains("--partition='batch'")
                .contains("--cpus-per-task=2")
                .contains("--output='/data/slurm-smoke/ansys-mock.out'")
                .contains("base64 -d");
    }

    @Test
    void shouldQueryStatusCancelAndTailLogsThroughSsh() {
        FakeExecutor executor = new FakeExecutor();
        executor.queue.add(new CommandExecResult(true, 0, "RUNNING\n", "", 10, false));
        SlurmSchedulerAdapter adapter = adapter(executor);
        SimJob job = job();
        job.setExternalJobId("25");

        assertThat(adapter.queryStatus(job)).isEqualTo(JobStatus.RUNNING);
        assertThat(executor.commands.get(0)).contains("sacct -j '25'").contains("squeue -h -j '25'");

        assertThat(adapter.cancel(job)).isTrue();
        assertThat(executor.commands.get(1)).isEqualTo("scancel '25'");

        executor.queue.add(new CommandExecResult(true, 0, "line1\nline2\n", "", 5, false));
        List<String> lines = adapter.tailLogLines(job, 50);
        assertThat(lines).containsExactly("line1", "line2");
        assertThat(executor.commands.get(2)).contains("tail -n 50").contains("/data/slurm-smoke/ansys-mock.out");
    }

    @Test
    void shouldFailFastWhenSubmitCommandFails() {
        FakeExecutor executor = new FakeExecutor();
        executor.queue.add(new CommandExecResult(false, 1, "", "sbatch: error: Invalid partition name specified", 10, false));
        SlurmSchedulerAdapter adapter = adapter(executor);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> adapter.submit(job()))
                .isInstanceOf(com.simcloud.common.exception.BusinessException.class)
                .hasMessageContaining("Slurm 作业提交失败")
                .hasMessageContaining("Invalid partition");
    }

    @Test
    void shouldKeepMockModeWhenModeIsMock() {
        FakeExecutor executor = new FakeExecutor();
        RemoteExecutorRouter router = new RemoteExecutorRouter(List.of(executor));
        SlurmSchedulerAdapter adapter = new SlurmSchedulerAdapter("mock", "", 22, "root", "",
                "batch", "/data/slurm-smoke", 30, router);
        SimJob job = job();
        SchedulerSubmitResult result = adapter.submit(job);
        assertThat(result.initialStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(result.externalJobId()).isNotBlank();
        assertThat(executor.commands).isEmpty();
    }
}
