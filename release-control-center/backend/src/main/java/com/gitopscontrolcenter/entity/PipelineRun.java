package com.gitopscontrolcenter.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.ZonedDateTime;

@Entity
@Table(name = "pipeline_runs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PipelineRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workflow_name", nullable = false)
    private String workflowName;

    @Column(name = "commit_sha", nullable = false)
    private String commitSha;

    @Column(nullable = false)
    private String branch;

    private String author;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String conclusion;

    @Column(name = "workflow_trigger")
    private String trigger;

    @Column(name = "build_status")
    private String buildStatus;

    @Column(name = "test_status")
    private String testStatus;

    @Column(name = "container_build_status")
    private String containerBuildStatus;

    @Column(name = "registry_publish_status")
    private String registryPublishStatus;

    @Column(name = "gitops_update_status")
    private String gitopsUpdateStatus;

    @Column(name = "html_url")
    private String htmlUrl;

    @Column(name = "started_at")
    private ZonedDateTime startedAt;

    @Column(name = "duration_seconds", nullable = false)
    private Integer durationSeconds;

    @Column(name = "image_tag")
    private String imageTag;

    @PrePersist
    protected void onCreate() {
        if (startedAt == null) startedAt = ZonedDateTime.now();
        if (branch == null) branch = "main";
        if (trigger == null) trigger = "push";
        if (buildStatus == null) buildStatus = "SUCCESS";
        if (testStatus == null) testStatus = "SUCCESS";
        if (containerBuildStatus == null) containerBuildStatus = "SUCCESS";
        if (registryPublishStatus == null) registryPublishStatus = "SUCCESS";
        if (gitopsUpdateStatus == null) gitopsUpdateStatus = "SUCCESS";
    }
}
