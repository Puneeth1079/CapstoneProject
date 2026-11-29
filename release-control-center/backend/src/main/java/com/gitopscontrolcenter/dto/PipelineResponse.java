package com.gitopscontrolcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PipelineResponse {

    private Long id;
    private String workflowName;
    private String commitSha;
    private String branch;
    private String author;
    private String status;
    private String conclusion;
    private String trigger;
    private String buildStatus;
    private String testStatus;
    private String containerBuildStatus;
    private String registryPublishStatus;
    private String gitopsUpdateStatus;
    private String htmlUrl;
    private ZonedDateTime startedAt;
    private Integer durationSeconds;
    private String imageTag;
}
