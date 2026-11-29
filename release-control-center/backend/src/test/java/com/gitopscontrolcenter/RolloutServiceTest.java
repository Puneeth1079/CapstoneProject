package com.gitopscontrolcenter;

import com.gitopscontrolcenter.dto.RolloutResponse;
import com.gitopscontrolcenter.entity.ReleaseExperiment;
import com.gitopscontrolcenter.entity.RolloutRecord;
import com.gitopscontrolcenter.repository.ReleaseExperimentRepository;
import com.gitopscontrolcenter.repository.RollbackEventRepository;
import com.gitopscontrolcenter.repository.RolloutRecordRepository;
import com.gitopscontrolcenter.service.interfaces.RolloutService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class RolloutServiceTest {

    @Autowired
    private RolloutService rolloutService;

    @Autowired
    private RolloutRecordRepository rolloutRecordRepository;

    @Autowired
    private ReleaseExperimentRepository experimentRepository;

    @Autowired
    private RollbackEventRepository rollbackEventRepository;

    @BeforeEach
    void setUp() {
        experimentRepository.deleteAll();
        rollbackEventRepository.deleteAll();

        rolloutRecordRepository.save(RolloutRecord.builder()
                .applicationName("cloudcart-backend")
                .namespace("cloudcart-system")
                .stableVersion("cloudcart-backend:v1.2.0")
                .canaryVersion("cloudcart-backend:a82fc31")
                .currentWeight(10)
                .currentStep(1)
                .phase("Progressing")
                .analysisStatus("Evaluating")
                .startedAt(ZonedDateTime.now())
                .build());
    }

    @Test
    @DisplayName("Verify 10-Stage Canary Stepper advances in 10% increments")
    void testTenStageCanaryProgression() {
        RolloutResponse initial = rolloutService.getRolloutByApplication("cloudcart-backend");
        assertEquals(10, initial.getCurrentWeight());
        assertEquals(1, initial.getCurrentStep());
        assertEquals(10, initial.getTotalSteps());
        assertEquals(90, initial.getStableWeight());
        assertEquals(10, initial.getCanaryWeight());

        // Promote to step 2 (20%)
        RolloutResponse step2 = rolloutService.promoteRollout("cloudcart-backend");
        assertEquals(20, step2.getCurrentWeight());
        assertEquals(2, step2.getCurrentStep());
        assertEquals(80, step2.getStableWeight());
        assertEquals(20, step2.getCanaryWeight());

        // Promote to step 3 (30%)
        RolloutResponse step3 = rolloutService.promoteRollout("cloudcart-backend");
        assertEquals(30, step3.getCurrentWeight());
        assertEquals(3, step3.getCurrentStep());
    }

    @Test
    @DisplayName("Verify Automated Rollback triggers when candidate violates thresholds under fault injection")
    void testAutomatedRollbackOnThresholdBreach() {
        // Activate HTTP_ERRORS experiment mode
        experimentRepository.save(ReleaseExperiment.builder()
                .mode("HTTP_ERRORS")
                .active(true)
                .startedAt(ZonedDateTime.now())
                .status("ACTIVE")
                .description("Simulating 50% HTTP errors")
                .build());

        RolloutResponse rollout = rolloutService.getRolloutByApplication("cloudcart-backend");

        // Rollout must immediately degrade and abort traffic to 0%
        assertEquals("Degraded", rollout.getPhase());
        assertEquals("Failed", rollout.getAnalysisStatus());
        assertEquals(0, rollout.getCurrentWeight());

        // Automated rollback event must be persisted in database
        assertEquals(1L, rollbackEventRepository.count());
        var rb = rollbackEventRepository.findAll().get(0);
        assertTrue(rb.getAutomatic());
        assertEquals("COMPLETED", rb.getStatus());
        assertEquals("cloudcart-backend:v1.2.0", rb.getRestoredVersion());
    }

    @Test
    @DisplayName("Verify Manual Abort operation restores traffic to stable release")
    void testManualAbort() {
        RolloutResponse aborted = rolloutService.abortRollout("cloudcart-backend");

        assertEquals("Degraded", aborted.getPhase());
        assertEquals(0, aborted.getCurrentWeight());
        assertEquals(1L, rollbackEventRepository.count());
    }
}
