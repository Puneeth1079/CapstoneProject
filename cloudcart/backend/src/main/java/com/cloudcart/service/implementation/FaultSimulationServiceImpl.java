package com.cloudcart.service.implementation;

import com.cloudcart.dto.FaultModeRequest;
import com.cloudcart.dto.FaultModeResponse;
import com.cloudcart.service.interfaces.FaultSimulationService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class FaultSimulationServiceImpl implements FaultSimulationService {

    @Value("${cloudcart.fault.default-mode:NORMAL}")
    private String defaultMode;

    @Value("${cloudcart.fault.preconfigured-candidate-fault:}")
    private String preconfiguredCandidateFault;

    @Value("${cloudcart.release.candidate:false}")
    private boolean isCandidateInstance;

    @Value("${cloudcart.release.version:v1.0.0}")
    private String appVersion;

    @Value("${cloudcart.release.type:stable}")
    private String releaseType;

    private String currentMode = "NORMAL";
    private double errorRate = 0.50; // 50% default error rate
    private long latencyMs = 2500;   // 2.5s demonstration delay
    private Integer durationSeconds = null;
    private String targetRevision = null;
    private boolean candidateOnly = true; // Default to protecting stable release
    private ZonedDateTime lastUpdated = ZonedDateTime.now();
    private ZonedDateTime expiresAt = null;

    private final Random random = new Random();
    private final AtomicInteger activeFaultGauge = new AtomicInteger(0);

    // Bounded memory buffer for MEMORY_PRESSURE simulation (safe bounded heap simulation)
    private final List<byte[]> memoryHolders = Collections.synchronizedList(new ArrayList<>());

    private final MeterRegistry meterRegistry;
    private Counter faultTriggerCounter;

    public FaultSimulationServiceImpl(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @PostConstruct
    public void init() {
        Gauge.builder("cloudcart.fault.active", activeFaultGauge, AtomicInteger::get)
                .description("Active fault mode state indicator (0=NORMAL, 1=HIGH_LATENCY, 2=HTTP_ERRORS, 3=FAILED_TRANSACTIONS, 4=CPU_PRESSURE, 5=MEMORY_PRESSURE)")
                .tags("release", releaseType, "version", appVersion)
                .register(meterRegistry);

        this.faultTriggerCounter = Counter.builder("cloudcart.fault.triggers")
                .description("Total number of simulated fault triggers")
                .tags("release", releaseType, "version", appVersion)
                .register(meterRegistry);

        // Preconfigured fault mode for canary demonstration:
        if (isCandidateInstance && preconfiguredCandidateFault != null && !preconfiguredCandidateFault.isBlank()) {
            log.info("Preconfiguring candidate fault mode '{}' on candidate instance version {}", preconfiguredCandidateFault, appVersion);
            setFaultMode(FaultModeRequest.builder()
                    .mode(preconfiguredCandidateFault.toUpperCase())
                    .durationSeconds(120)
                    .candidateOnly(true)
                    .targetRevision(appVersion)
                    .build());
        } else {
            this.currentMode = defaultMode != null ? defaultMode.toUpperCase() : "NORMAL";
            updateGauge();
        }
    }

    @Override
    public synchronized FaultModeResponse setFaultMode(FaultModeRequest request) {
        String mode = request.getMode() != null ? request.getMode().toUpperCase() : "NORMAL";
        this.currentMode = mode;

        if (request.getErrorRate() != null && request.getErrorRate() >= 0 && request.getErrorRate() <= 1.0) {
            this.errorRate = request.getErrorRate();
        } else if ("HTTP_ERRORS".equals(mode)) {
            this.errorRate = 0.50;
        }

        if (request.getLatencyMs() != null && request.getLatencyMs() >= 0) {
            this.latencyMs = request.getLatencyMs();
        } else if ("HIGH_LATENCY".equals(mode)) {
            this.latencyMs = 2500;
        }

        if (request.getTargetRevision() != null && !request.getTargetRevision().isBlank()) {
            this.targetRevision = request.getTargetRevision();
        } else {
            this.targetRevision = null;
        }

        if (request.getCandidateOnly() != null) {
            this.candidateOnly = request.getCandidateOnly();
        } else {
            this.candidateOnly = true; // Protect stable by default
        }

        this.durationSeconds = request.getDurationSeconds();
        this.lastUpdated = ZonedDateTime.now();

        if (this.durationSeconds != null && this.durationSeconds > 0) {
            this.expiresAt = this.lastUpdated.plusSeconds(this.durationSeconds);
        } else {
            this.expiresAt = null;
        }

        // Apply/release memory holders
        if ("MEMORY_PRESSURE".equals(this.currentMode)) {
            allocateBoundedMemory();
        } else {
            clearBoundedMemory();
        }

        updateGauge();
        log.info("Fault mode changed to: {} (errorRate={}, latencyMs={}, durationSeconds={}, targetRevision={}, candidateOnly={})",
                currentMode, errorRate, latencyMs, durationSeconds, targetRevision, candidateOnly);

        return getFaultMode();
    }

    @Override
    public synchronized FaultModeResponse getFaultMode() {
        checkExpiration();

        String desc = switch (currentMode) {
            case "HIGH_LATENCY" -> "Injecting bounded artificial delay (" + latencyMs + "ms) on candidate requests to verify P95 rollback threshold";
            case "HTTP_ERRORS" -> "Returning HTTP 500 Internal Server Errors on " + (int)(errorRate * 100) + "% of candidate requests";
            case "FAILED_TRANSACTIONS" -> "Simulating order placement transaction failures without database corruption";
            case "CPU_PRESSURE" -> "Executing bounded CPU computation stress loops (300ms)";
            case "MEMORY_PRESSURE" -> "Allocating bounded temporary memory buffers (approx 50MB safe heap)";
            default -> "System operating under normal baseline condition";
        };

        Long remaining = null;
        if (expiresAt != null) {
            long diff = Duration.between(ZonedDateTime.now(), expiresAt).getSeconds();
            remaining = Math.max(0, diff);
        }

        return FaultModeResponse.builder()
                .activeMode(currentMode)
                .errorRate(errorRate)
                .latencyMs(latencyMs)
                .active(!"NORMAL".equals(currentMode))
                .description(desc)
                .updatedTime(lastUpdated)
                .durationSeconds(durationSeconds)
                .targetRevision(targetRevision)
                .candidateOnly(candidateOnly)
                .isCandidateInstance(isCandidateInstance)
                .appVersion(appVersion)
                .releaseType(releaseType)
                .expiresAt(expiresAt)
                .remainingSeconds(remaining)
                .build();
    }

    @Override
    public synchronized FaultModeResponse resetFaultMode() {
        clearBoundedMemory();
        return setFaultMode(FaultModeRequest.builder().mode("NORMAL").build());
    }

    @Override
    public void evaluateAndApplyFault() {
        checkExpiration();

        if ("NORMAL".equals(currentMode)) {
            return;
        }

        // Check targeting rules: protect stable release from candidate experiments
        if (!shouldApplyToThisInstance()) {
            return;
        }

        faultTriggerCounter.increment();

        switch (currentMode) {
            case "HIGH_LATENCY" -> {
                try {
                    log.warn("Fault Injection [HIGH_LATENCY]: Sleeping for {}ms on candidate instance ({})", latencyMs, appVersion);
                    Thread.sleep(latencyMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            case "HTTP_ERRORS" -> {
                if (random.nextDouble() < errorRate) {
                    log.warn("Fault Injection [HTTP_ERRORS]: Injecting simulated HTTP 500 Internal Server Error on candidate ({})", appVersion);
                    throw new RuntimeException("Simulated Fault Mode: Controlled HTTP 500 Internal Server Error for Argo Rollout analysis validation");
                }
            }
            case "CPU_PRESSURE" -> {
                long startTime = System.currentTimeMillis();
                log.warn("Fault Injection [CPU_PRESSURE]: Executing bounded CPU computation loop on candidate ({})", appVersion);
                while (System.currentTimeMillis() - startTime < 300) {
                    Math.sqrt(random.nextDouble() * random.nextDouble() * 99999.0);
                }
            }
            case "MEMORY_PRESSURE" -> {
                // Keep memory buffer fresh
                if (memoryHolders.isEmpty()) {
                    allocateBoundedMemory();
                }
            }
        }
    }

    @Override
    public boolean shouldFailTransaction() {
        checkExpiration();

        if ("FAILED_TRANSACTIONS".equals(currentMode)) {
            if (!shouldApplyToThisInstance()) {
                return false;
            }
            faultTriggerCounter.increment();
            return random.nextDouble() < errorRate;
        }
        return false;
    }

    private boolean shouldApplyToThisInstance() {
        if (!candidateOnly) {
            return true; // Apply globally
        }

        // If running in local standalone development (outside Kubernetes cluster),
        // apply fault to this instance so local demonstrations function seamlessly
        boolean isKubernetesEnvironment = System.getenv("KUBERNETES_SERVICE_HOST") != null;
        if (!isKubernetesEnvironment) {
            return true;
        }

        // If target revision is explicitly specified, match against it
        if (targetRevision != null && !targetRevision.isBlank()) {
            return targetRevision.equalsIgnoreCase(appVersion) || targetRevision.equalsIgnoreCase(releaseType);
        }

        // If candidate-only is requested without specific revision in Kubernetes, only candidate/canary instances qualify
        return isCandidateInstance || "canary".equalsIgnoreCase(releaseType);
    }

    @Scheduled(fixedRate = 5000)
    public synchronized void scheduledCheck() {
        checkExpiration();
    }

    private void checkExpiration() {
        if (expiresAt != null && ZonedDateTime.now().isAfter(expiresAt)) {
            log.info("Fault mode '{}' has reached its configured duration of {}s. Auto-reverting to NORMAL.", currentMode, durationSeconds);
            this.currentMode = "NORMAL";
            this.expiresAt = null;
            this.durationSeconds = null;
            this.targetRevision = null;
            clearBoundedMemory();
            updateGauge();
        }
    }

    private void allocateBoundedMemory() {
        clearBoundedMemory();
        try {
            log.info("Allocating bounded memory buffers (approx 50MB) for MEMORY_PRESSURE fault simulation");
            // Allocate 5 chunks of 10MB = 50MB safely
            for (int i = 0; i < 5; i++) {
                memoryHolders.add(new byte[10 * 1024 * 1024]);
            }
        } catch (OutOfMemoryError e) {
            log.error("Out of memory during fault simulation buffer allocation, clearing", e);
            clearBoundedMemory();
        }
    }

    private void clearBoundedMemory() {
        if (!memoryHolders.isEmpty()) {
            memoryHolders.clear();
            System.gc();
            log.info("Cleared bounded memory fault simulation buffers");
        }
    }

    private void updateGauge() {
        int code = switch (currentMode) {
            case "HIGH_LATENCY" -> 1;
            case "HTTP_ERRORS" -> 2;
            case "FAILED_TRANSACTIONS" -> 3;
            case "CPU_PRESSURE" -> 4;
            case "MEMORY_PRESSURE" -> 5;
            default -> 0;
        };
        activeFaultGauge.set(code);
    }
}
