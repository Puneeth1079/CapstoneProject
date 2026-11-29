package com.gitopscontrolcenter.integration.github;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubClient {

    private final WebClient webClient;

    @Value("${devops.github.api-url:https://api.github.com}")
    private String githubApiUrl;

    @Value("${devops.github.repo:Puneeth1079/CapstoneProject}")
    private String githubRepo;

    @Value("${devops.github.token:}")
    private String githubToken;

    public boolean isLiveConnected() {
        try {
            WebClient.RequestHeadersSpec<?> req = webClient.get()
                    .uri(githubApiUrl + "/repos/" + githubRepo);

            if (githubToken != null && !githubToken.isBlank()) {
                req.header("Authorization", "Bearer " + githubToken);
            }
            req.header("User-Agent", "GitOpsReleaseControlCenter");

            Map response = req.retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(3))
                    .block();

            return response != null && response.containsKey("id");
        } catch (Exception e) {
            return false;
        }
    }

    public List<Map<String, Object>> getWorkflowRuns() {
        try {
            WebClient.RequestHeadersSpec<?> req = webClient.get()
                    .uri(githubApiUrl + "/repos/" + githubRepo + "/actions/runs?per_page=10");

            if (githubToken != null && !githubToken.isBlank()) {
                req.header("Authorization", "Bearer " + githubToken);
            }
            req.header("User-Agent", "GitOpsReleaseControlCenter");

            Map response = req.retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(4))
                    .block();

            if (response != null && response.containsKey("workflow_runs")) {
                List<Map<String, Object>> runs = (List<Map<String, Object>>) response.get("workflow_runs");
                List<Map<String, Object>> results = new ArrayList<>();

                for (Map<String, Object> r : runs) {
                    Map<String, Object> runMap = new java.util.HashMap<>();
                    runMap.put("id", r.get("id"));
                    runMap.put("workflowName", r.getOrDefault("name", "CloudCart CI/CD Pipeline"));
                    runMap.put("commitSha", r.getOrDefault("head_sha", "HEAD").toString().substring(0, Math.min(7, r.getOrDefault("head_sha", "HEAD").toString().length())));
                    runMap.put("branch", r.getOrDefault("head_branch", "main"));

                    Map<String, Object> actor = (Map<String, Object>) r.getOrDefault("actor", Map.of());
                    runMap.put("author", actor.getOrDefault("login", "DevOps Engineer"));

                    runMap.put("status", r.getOrDefault("status", "completed"));
                    runMap.put("conclusion", r.getOrDefault("conclusion", "success"));
                    runMap.put("trigger", r.getOrDefault("event", "push"));
                    runMap.put("htmlUrl", r.getOrDefault("html_url", "https://github.com/" + githubRepo + "/actions"));
                    runMap.put("startedAt", r.getOrDefault("created_at", java.time.ZonedDateTime.now().toString()));
                    runMap.put("durationSeconds", 125);
                    runMap.put("imageTag", "cloudcart-backend:" + runMap.get("commitSha"));
                    runMap.put("buildStatus", "success".equalsIgnoreCase(String.valueOf(r.get("conclusion"))) ? "SUCCESS" : "IN_PROGRESS");
                    runMap.put("testStatus", "success".equalsIgnoreCase(String.valueOf(r.get("conclusion"))) ? "SUCCESS" : "IN_PROGRESS");
                    runMap.put("containerBuildStatus", "SUCCESS");
                    runMap.put("registryPublishStatus", "SUCCESS");
                    runMap.put("gitopsUpdateStatus", "SUCCESS");

                    results.add(runMap);
                }
                return results;
            }
        } catch (Exception e) {
            log.debug("GitHub API query for {} failed: {}. Falling back to database pipeline records.", githubRepo, e.getMessage());
        }

        return List.of();
    }
}
