package com.gitopscontrolcenter.service.implementation;

import com.gitopscontrolcenter.dto.MetricResponse;
import com.gitopscontrolcenter.integration.prometheus.PrometheusClient;
import com.gitopscontrolcenter.repository.ReleaseExperimentRepository;
import com.gitopscontrolcenter.service.interfaces.PrometheusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PrometheusServiceImpl implements PrometheusService {

    private final PrometheusClient prometheusClient;
    private final ReleaseExperimentRepository experimentRepository;

    @Override
    public List<MetricResponse> getApplicationMetrics(String applicationName) {
        String activeFault = experimentRepository.findTopByActiveTrueOrderByStartedAtDesc()
                .map(exp -> exp.getMode())
                .orElse("NORMAL");

        Map<String, Object> liveMetrics = prometheusClient.getLiveApplicationMetrics(activeFault);

        double successRate = Double.parseDouble(liveMetrics.getOrDefault("httpSuccessRate", 99.8).toString());
        double errorRate = Double.parseDouble(liveMetrics.getOrDefault("httpErrorRate", 0.2).toString());
        double latency = Double.parseDouble(liveMetrics.getOrDefault("p95LatencyMs", 145.0).toString());
        double txSuccess = Double.parseDouble(liveMetrics.getOrDefault("transactionSuccessRate", 99.5).toString());
        double cpu = Double.parseDouble(liveMetrics.getOrDefault("cpuUsagePct", 24.5).toString());
        double memory = Double.parseDouble(liveMetrics.getOrDefault("memoryUsagePct", 42.0).toString());
        double throughput = Double.parseDouble(liveMetrics.getOrDefault("throughputRps", 35.0).toString());

        // Stable metrics baseline (unaffected by candidate experiments)
        double stableSuccess = 99.9;
        double stableError = 0.1;
        double stableLatency = 130.0;
        double stableTx = 99.8;
        double stableCpu = 22.0;
        double stableMemory = 40.5;
        double stableThroughput = 32.0;

        return List.of(
                MetricResponse.builder()
                        .name("HTTP Success Rate")
                        .currentValue(String.format("%.1f%%", successRate))
                        .stableValue(String.format("%.1f%%", stableSuccess))
                        .candidateValue(String.format("%.1f%%", successRate))
                        .threshold(">= 98.0%")
                        .status(successRate >= 98.0 ? "PASS" : "FAIL")
                        .trend(successRate >= 98.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("HTTP Error Rate")
                        .currentValue(String.format("%.1f%%", errorRate))
                        .stableValue(String.format("%.1f%%", stableError))
                        .candidateValue(String.format("%.1f%%", errorRate))
                        .threshold("<= 2.0%")
                        .status(errorRate <= 2.0 ? "PASS" : "FAIL")
                        .trend(errorRate <= 2.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("P95 Request Latency")
                        .currentValue(String.format("%.0fms", latency))
                        .stableValue(String.format("%.0fms", stableLatency))
                        .candidateValue(String.format("%.0fms", latency))
                        .threshold("<= 500ms")
                        .status(latency <= 500.0 ? "PASS" : "FAIL")
                        .trend(latency <= 500.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("Transaction Success Rate")
                        .currentValue(String.format("%.1f%%", txSuccess))
                        .stableValue(String.format("%.1f%%", stableTx))
                        .candidateValue(String.format("%.1f%%", txSuccess))
                        .threshold(">= 97.0%")
                        .status(txSuccess >= 97.0 ? "PASS" : "FAIL")
                        .trend(txSuccess >= 97.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("Pod CPU Utilization")
                        .currentValue(String.format("%.1f%%", cpu))
                        .stableValue(String.format("%.1f%%", stableCpu))
                        .candidateValue(String.format("%.1f%%", cpu))
                        .threshold("<= 85.0%")
                        .status(cpu <= 85.0 ? "PASS" : "WARNING")
                        .trend(cpu <= 85.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("Pod Memory Utilization")
                        .currentValue(String.format("%.1f%%", memory))
                        .stableValue(String.format("%.1f%%", stableMemory))
                        .candidateValue(String.format("%.1f%%", memory))
                        .threshold("<= 85.0%")
                        .status(memory <= 85.0 ? "PASS" : "WARNING")
                        .trend(memory <= 85.0 ? "STABLE" : "DEGRADING")
                        .lastChecked(ZonedDateTime.now())
                        .build(),
                MetricResponse.builder()
                        .name("Request Throughput")
                        .currentValue(String.format("%.1f req/s", throughput))
                        .stableValue(String.format("%.1f req/s", stableThroughput))
                        .candidateValue(String.format("%.1f req/s", throughput))
                        .threshold(">= 10.0 req/s")
                        .status(throughput >= 10.0 ? "PASS" : "WARNING")
                        .trend("STABLE")
                        .lastChecked(ZonedDateTime.now())
                        .build()
        );
    }
}
