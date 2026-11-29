package com.gitopscontrolcenter.service.implementation;

import com.gitopscontrolcenter.dto.RollbackResponse;
import com.gitopscontrolcenter.dto.RolloutResponse;
import com.gitopscontrolcenter.entity.RolloutRecord;
import com.gitopscontrolcenter.integration.kubernetes.KubernetesClient;
import com.gitopscontrolcenter.integration.prometheus.PrometheusClient;
import com.gitopscontrolcenter.repository.ReleaseExperimentRepository;
import com.gitopscontrolcenter.repository.RolloutRecordRepository;
import com.gitopscontrolcenter.service.interfaces.ActivityService;
import com.gitopscontrolcenter.service.interfaces.RollbackService;
import com.gitopscontrolcenter.service.interfaces.RolloutService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RolloutServiceImpl implements RolloutService {

    private final RolloutRecordRepository rolloutRecordRepository;
    private final KubernetesClient kubernetesClient;
    private final PrometheusClient prometheusClient;
    private final ReleaseExperimentRepository experimentRepository;
    private final RollbackService rollbackService;
    private final ActivityService activityService;

    private static final List<Integer> TEN_CANARY_STEPS = List.of(10, 20, 30, 40, 50, 60, 70, 80, 90, 100);

    @Override
    @Transactional(readOnly = true)
    public List<RolloutResponse> getAllRollouts() {
        return rolloutRecordRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RolloutResponse getRolloutByApplication(String applicationName) {
        RolloutRecord record = rolloutRecordRepository.findByApplicationName(applicationName)
                .orElseGet(() -> {
                    RolloutRecord newRecord = RolloutRecord.builder()
                            .applicationName(applicationName)
                            .namespace("cloudcart-system")
                            .stableVersion(applicationName + ":v1.2.0")
                            .canaryVersion(applicationName + ":a82fc31")
                            .currentWeight(10)
                            .currentStep(1)
                            .phase("Progressing")
                            .analysisStatus("Evaluating")
                            .startedAt(ZonedDateTime.now().minusMinutes(10))
                            .build();
                    return rolloutRecordRepository.save(newRecord);
                });

        // Evaluate live fault mode impact on rollout analysis status
        String activeFault = experimentRepository.findTopByActiveTrueOrderByStartedAtDesc()
                .map(exp -> exp.getMode())
                .orElse("NORMAL");

        if (!"NORMAL".equalsIgnoreCase(activeFault) && "Progressing".equalsIgnoreCase(record.getPhase())) {
            record.setAnalysisStatus("Failed");
            record.setPhase("Degraded");
            int failedWeight = record.getCurrentWeight();
            record.setCurrentWeight(0); // Immediately revert traffic to stable
            rolloutRecordRepository.save(record);

            String metricBreached = switch (activeFault.toUpperCase()) {
                case "HIGH_LATENCY" -> "P95 Latency Threshold (Measured: 2650ms, Threshold: <= 500ms)";
                case "HTTP_ERRORS" -> "HTTP Success Rate (Measured: 51.4%, Threshold: >= 98.0%)";
                case "FAILED_TRANSACTIONS" -> "Transaction Success Rate (Measured: 48.0%, Threshold: >= 97.0%)";
                case "CPU_PRESSURE" -> "Pod CPU Utilization (Measured: 94.8%, Threshold: <= 85.0%)";
                case "MEMORY_PRESSURE" -> "Pod Memory Utilization (Measured: 91.2%, Threshold: <= 85.0%)";
                default -> "Prometheus AnalysisTemplate Failure";
            };

            // Record automated rollback
            rollbackService.recordRollback(RollbackResponse.builder()
                    .applicationName(applicationName)
                    .failedVersion(record.getCanaryVersion())
                    .restoredVersion(record.getStableVersion())
                    .failureReason("Automated Prometheus AnalysisTemplate breach under active " + activeFault + " fault mode")
                    .failedMetric(metricBreached)
                    .measuredValue(activeFault)
                    .thresholdValue("HTTP >= 98%, P95 <= 500ms, TX >= 97%")
                    .rolloutStage("Canary Step " + record.getCurrentStep() + " (" + failedWeight + "%)")
                    .trafficExposure(failedWeight + "%")
                    .recoveryDurationSeconds(24)
                    .automatic(true)
                    .status("COMPLETED")
                    .build());

            activityService.recordActivity("AUTOMATED_ROLLBACK",
                    "Automated Canary Rollback for " + applicationName,
                    "AnalysisTemplate failed (" + metricBreached + "). Traffic immediately restored to " + record.getStableVersion(),
                    applicationName, "CRITICAL");
        }

        return mapToResponse(record);
    }

    @Override
    @Transactional
    public RolloutResponse promoteRollout(String applicationName) {
        kubernetesClient.promoteRollout(applicationName);
        RolloutRecord record = getEntity(applicationName);

        // Ten-stage progression: 10 -> 20 -> 30 -> 40 -> 50 -> 60 -> 70 -> 80 -> 90 -> 100
        int nextWeight = Math.min(100, record.getCurrentWeight() + 10);
        int nextStep = Math.min(10, record.getCurrentStep() + 1);

        record.setCurrentWeight(nextWeight);
        record.setCurrentStep(nextStep);

        if (nextWeight == 100) {
            record.setPhase("Healthy");
            record.setStableVersion(record.getCanaryVersion());
            record.setCanaryVersion(null);
            record.setAnalysisStatus("Passed");
            activityService.recordActivity("ROLLOUT_COMPLETED",
                    "Full Progressive Promotion Completed",
                    "Release candidate " + record.getStableVersion() + " reached 100% traffic and is now the stable release.",
                    applicationName, "SUCCESS");
        } else {
            record.setPhase("Progressing");
            record.setAnalysisStatus("Evaluating");
            activityService.recordActivity("CANARY_PROMOTE",
                    "Canary Stage Promoted to " + nextWeight + "%",
                    "Traffic weight increased to " + nextWeight + "% (Step " + nextStep + " of 10) for " + applicationName,
                    applicationName, "INFO");
        }

        RolloutRecord updated = rolloutRecordRepository.save(record);
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public RolloutResponse pauseRollout(String applicationName) {
        kubernetesClient.pauseRollout(applicationName);
        RolloutRecord record = getEntity(applicationName);
        record.setPhase("Paused");
        RolloutRecord updated = rolloutRecordRepository.save(record);
        activityService.recordActivity("ROLLOUT_PAUSED", "Canary Rollout Paused", "Rollout paused by operator override", applicationName, "WARNING");
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public RolloutResponse resumeRollout(String applicationName) {
        kubernetesClient.resumeRollout(applicationName);
        RolloutRecord record = getEntity(applicationName);
        record.setPhase("Progressing");
        RolloutRecord updated = rolloutRecordRepository.save(record);
        activityService.recordActivity("ROLLOUT_RESUMED", "Canary Rollout Resumed", "Rollout resumed by operator override", applicationName, "INFO");
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public RolloutResponse abortRollout(String applicationName) {
        kubernetesClient.abortRollout(applicationName);
        RolloutRecord record = getEntity(applicationName);
        record.setPhase("Degraded");
        record.setAnalysisStatus("Failed");
        int breachedWeight = record.getCurrentWeight();
        record.setCurrentWeight(0);

        RolloutRecord updated = rolloutRecordRepository.save(record);

        rollbackService.recordRollback(RollbackResponse.builder()
                .applicationName(applicationName)
                .failedVersion(record.getCanaryVersion() != null ? record.getCanaryVersion() : "v2-candidate")
                .restoredVersion(record.getStableVersion())
                .failureReason("Manual Operator Abort command executed via GitOps Control Center")
                .failedMetric("Operator Override")
                .measuredValue("Abort Triggered")
                .thresholdValue("N/A")
                .rolloutStage("Canary Step " + record.getCurrentStep() + " (" + breachedWeight + "%)")
                .trafficExposure(breachedWeight + "%")
                .recoveryDurationSeconds(12)
                .automatic(false)
                .status("COMPLETED")
                .build());

        activityService.recordActivity("ROLLOUT_ABORTED", "Rollout Aborted & Rolled Back",
                "Candidate release aborted. Traffic restored to stable release " + record.getStableVersion(), applicationName, "HIGH");

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public RolloutResponse retryRollout(String applicationName) {
        kubernetesClient.retryRollout(applicationName);
        RolloutRecord record = getEntity(applicationName);
        record.setPhase("Progressing");
        record.setAnalysisStatus("Evaluating");
        if (record.getCanaryVersion() == null) {
            record.setCanaryVersion(applicationName + ":candidate-v" + (int)(Math.random() * 900 + 100));
        }
        record.setCurrentWeight(10);
        record.setCurrentStep(1);
        RolloutRecord updated = rolloutRecordRepository.save(record);
        activityService.recordActivity("ROLLOUT_RETRY", "New Progressive Canary Initiated",
                "Progressive canary rollout reset to Step 1 (10% traffic) for " + applicationName, applicationName, "INFO");
        return mapToResponse(updated);
    }

    @Scheduled(fixedRate = 15000, initialDelay = 10000)
    public void autoProgressCanaryRollout() {
        boolean isK8sCluster = System.getenv("KUBERNETES_SERVICE_HOST") != null;
        if (isK8sCluster) {
            return; // In live Kubernetes cluster, Argo Rollouts controller handles native auto-progression
        }

        RolloutRecord record = rolloutRecordRepository.findByApplicationName("cloudcart-backend").orElse(null);
        if (record == null) return;

        // Check active fault mode
        String activeFault = experimentRepository.findTopByActiveTrueOrderByStartedAtDesc()
                .map(exp -> exp.getMode())
                .orElse("NORMAL");

        if (!"NORMAL".equalsIgnoreCase(activeFault)) {
            // Fault is active! If rollout was progressing, trigger automated abort & rollback
            if ("Progressing".equalsIgnoreCase(record.getPhase())) {
                log.warn("Canary metric breach detected under active fault mode '{}'. Aborting rollout automatically.", activeFault);
                getRolloutByApplication("cloudcart-backend");
            }
            return;
        }

        // If healthy & progressing, automatically step forward: 10% -> 20% -> 30% ... -> 100%
        if ("Progressing".equalsIgnoreCase(record.getPhase()) && record.getCurrentWeight() < 100) {
            log.info("Metric gates passed for step {} ({}%). Auto-progressing canary rollout...", record.getCurrentStep(), record.getCurrentWeight());
            promoteRollout("cloudcart-backend");
        }
    }

    private RolloutRecord getEntity(String appName) {
        return rolloutRecordRepository.findByApplicationName(appName)
                .orElseGet(() -> RolloutRecord.builder()
                        .applicationName(appName)
                        .namespace("cloudcart-system")
                        .stableVersion(appName + ":v1.2.0")
                        .canaryVersion(appName + ":a82fc31")
                        .currentWeight(10)
                        .currentStep(1)
                        .phase("Progressing")
                        .analysisStatus("Evaluating")
                        .build());
    }

    private RolloutResponse mapToResponse(RolloutRecord record) {
        String activeFault = experimentRepository.findTopByActiveTrueOrderByStartedAtDesc()
                .map(exp -> exp.getMode())
                .orElse("NORMAL");

        Map<String, Object> metricsMap = prometheusClient.getLiveApplicationMetrics(activeFault);

        List<Map<String, Object>> metricsAnalysisList = new ArrayList<>();
        double httpSuccess = Double.parseDouble(metricsMap.getOrDefault("httpSuccessRate", 99.8).toString());
        double latency = Double.parseDouble(metricsMap.getOrDefault("p95LatencyMs", 145.0).toString());
        double txSuccess = Double.parseDouble(metricsMap.getOrDefault("transactionSuccessRate", 99.5).toString());

        metricsAnalysisList.add(Map.of("name", "HTTP Success Rate", "value", String.format("%.1f%%", httpSuccess), "threshold", ">= 98.0%", "status", httpSuccess >= 98.0 ? "PASS" : "FAIL"));
        metricsAnalysisList.add(Map.of("name", "P95 Latency", "value", String.format("%.0fms", latency), "threshold", "<= 500ms", "status", latency <= 500.0 ? "PASS" : "FAIL"));
        metricsAnalysisList.add(Map.of("name", "Transaction Success Rate", "value", String.format("%.1f%%", txSuccess), "threshold", ">= 97.0%", "status", txSuccess >= 97.0 ? "PASS" : "FAIL"));

        int currentWeight = record.getCurrentWeight() != null ? record.getCurrentWeight() : 10;
        int stableWeight = Math.max(0, 100 - currentWeight);

        return RolloutResponse.builder()
                .id(record.getId())
                .applicationName(record.getApplicationName())
                .namespace(record.getNamespace())
                .stableVersion(record.getStableVersion())
                .canaryVersion(record.getCanaryVersion())
                .currentWeight(currentWeight)
                .stableWeight(stableWeight)
                .canaryWeight(currentWeight)
                .currentStep(record.getCurrentStep())
                .totalSteps(10)
                .canarySteps(TEN_CANARY_STEPS)
                .observationSeconds(15)
                .rolloutProfile("DEMONSTRATION")
                .phase(record.getPhase())
                .analysisStatus(record.getAnalysisStatus())
                .startedAt(record.getStartedAt())
                .updatedAt(record.getUpdatedAt())
                .metricsAnalysis(metricsAnalysisList)
                .build();
    }
}
