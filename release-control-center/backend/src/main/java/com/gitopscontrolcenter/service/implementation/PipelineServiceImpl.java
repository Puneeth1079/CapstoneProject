package com.gitopscontrolcenter.service.implementation;

import com.gitopscontrolcenter.dto.PipelineResponse;
import com.gitopscontrolcenter.entity.PipelineRun;
import com.gitopscontrolcenter.integration.github.GitHubClient;
import com.gitopscontrolcenter.repository.PipelineRunRepository;
import com.gitopscontrolcenter.service.interfaces.PipelineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PipelineServiceImpl implements PipelineService {

    private final GitHubClient gitHubClient;
    private final PipelineRunRepository pipelineRunRepository;

    @Override
    public List<PipelineResponse> getPipelineRuns() {
        List<Map<String, Object>> liveRuns = gitHubClient.getWorkflowRuns();

        if (liveRuns != null && !liveRuns.isEmpty()) {
            return liveRuns.stream().map(run -> PipelineResponse.builder()
                    .id(Long.valueOf(run.getOrDefault("id", 101).toString()))
                    .workflowName((String) run.getOrDefault("workflowName", "CloudCart CI/CD Pipeline"))
                    .commitSha((String) run.getOrDefault("commitSha", "a82fc31"))
                    .branch((String) run.getOrDefault("branch", "main"))
                    .author((String) run.getOrDefault("author", "DevOps Engineer"))
                    .status((String) run.getOrDefault("status", "completed"))
                    .conclusion((String) run.getOrDefault("conclusion", "success"))
                    .trigger((String) run.getOrDefault("trigger", "push"))
                    .buildStatus((String) run.getOrDefault("buildStatus", "SUCCESS"))
                    .testStatus((String) run.getOrDefault("testStatus", "SUCCESS"))
                    .containerBuildStatus((String) run.getOrDefault("containerBuildStatus", "SUCCESS"))
                    .registryPublishStatus((String) run.getOrDefault("registryPublishStatus", "SUCCESS"))
                    .gitopsUpdateStatus((String) run.getOrDefault("gitopsUpdateStatus", "SUCCESS"))
                    .htmlUrl((String) run.getOrDefault("htmlUrl", "https://github.com/Puneeth1079/CapstoneProject/actions"))
                    .startedAt(ZonedDateTime.now().minusMinutes(25))
                    .durationSeconds(Integer.valueOf(run.getOrDefault("durationSeconds", 125).toString()))
                    .imageTag((String) run.getOrDefault("imageTag", "cloudcart-backend:" + run.getOrDefault("commitSha", "a82fc31")))
                    .build()
            ).collect(Collectors.toList());
        }

        // Fallback to persistent database records
        List<PipelineRun> saved = pipelineRunRepository.findTop15ByOrderByStartedAtDesc();
        if (saved != null && !saved.isEmpty()) {
            return saved.stream().map(p -> PipelineResponse.builder()
                    .id(p.getId())
                    .workflowName(p.getWorkflowName())
                    .commitSha(p.getCommitSha())
                    .branch(p.getBranch())
                    .author(p.getAuthor())
                    .status(p.getStatus())
                    .conclusion(p.getConclusion())
                    .trigger(p.getTrigger() != null ? p.getTrigger() : "push")
                    .buildStatus(p.getBuildStatus() != null ? p.getBuildStatus() : "SUCCESS")
                    .testStatus(p.getTestStatus() != null ? p.getTestStatus() : "SUCCESS")
                    .containerBuildStatus(p.getContainerBuildStatus() != null ? p.getContainerBuildStatus() : "SUCCESS")
                    .registryPublishStatus(p.getRegistryPublishStatus() != null ? p.getRegistryPublishStatus() : "SUCCESS")
                    .gitopsUpdateStatus(p.getGitopsUpdateStatus() != null ? p.getGitopsUpdateStatus() : "SUCCESS")
                    .htmlUrl(p.getHtmlUrl() != null ? p.getHtmlUrl() : "https://github.com/Puneeth1079/CapstoneProject/actions")
                    .startedAt(p.getStartedAt())
                    .durationSeconds(p.getDurationSeconds())
                    .imageTag(p.getImageTag())
                    .build()
            ).collect(Collectors.toList());
        }

        return List.of();
    }
}
