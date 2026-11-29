package com.gitopscontrolcenter;

import com.gitopscontrolcenter.dto.DoraMetricsResponse;
import com.gitopscontrolcenter.entity.DeploymentEntity;
import com.gitopscontrolcenter.entity.RollbackEvent;
import com.gitopscontrolcenter.repository.DeploymentRepository;
import com.gitopscontrolcenter.repository.RollbackEventRepository;
import com.gitopscontrolcenter.service.interfaces.DoraMetricsService;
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
public class DoraMetricsServiceTest {

    @Autowired
    private DoraMetricsService doraMetricsService;

    @Autowired
    private DeploymentRepository deploymentRepository;

    @Autowired
    private RollbackEventRepository rollbackEventRepository;

    @Test
    @DisplayName("Verify Change Failure Rate is mathematically consistent and strictly bounded between 0% and 100%")
    void testChangeFailureRateBounded() {
        deploymentRepository.deleteAll();
        rollbackEventRepository.deleteAll();

        // 10 deployments, 2 failed
        for (int i = 0; i < 8; i++) {
            deploymentRepository.save(DeploymentEntity.builder()
                    .applicationName("cloudcart-backend")
                    .version("v1.0." + i)
                    .commitSha("sha" + i)
                    .status("SUCCESS")
                    .environment("production")
                    .startedAt(ZonedDateTime.now().minusHours(5))
                    .completedAt(ZonedDateTime.now().minusHours(4))
                    .build());
        }

        for (int i = 8; i < 10; i++) {
            deploymentRepository.save(DeploymentEntity.builder()
                    .applicationName("cloudcart-backend")
                    .version("v1.0." + i)
                    .commitSha("sha" + i)
                    .status("FAILED")
                    .environment("production")
                    .startedAt(ZonedDateTime.now().minusHours(3))
                    .completedAt(ZonedDateTime.now().minusHours(2))
                    .build());

            rollbackEventRepository.save(RollbackEvent.builder()
                    .applicationName("cloudcart-backend")
                    .failedVersion("v1.0." + i)
                    .restoredVersion("v1.0.7")
                    .failureReason("Automated threshold breach")
                    .failedMetric("HTTP Success Rate")
                    .measuredValue("50%")
                    .thresholdValue(">= 98%")
                    .recoveryDurationSeconds(25)
                    .automatic(true)
                    .status("COMPLETED")
                    .detectedAt(ZonedDateTime.now().minusHours(3))
                    .recoveredAt(ZonedDateTime.now().minusHours(3).plusSeconds(25))
                    .build());
        }

        DoraMetricsResponse res = doraMetricsService.getDoraMetrics("daily");

        assertNotNull(res);
        assertEquals(10L, res.getTotalDeployments());
        assertEquals(8L, res.getSuccessfulDeployments());
        assertEquals(2L, res.getFailedDeployments());

        // CFR must be exactly 20.0% (not 650%)
        assertEquals(20.0, res.getChangeFailureRatePct(), 0.1);
        assertTrue(res.getChangeFailureRatePct() >= 0.0 && res.getChangeFailureRatePct() <= 100.0);

        // MTTR must be non-negative and derived from recovery duration
        assertTrue(res.getMttrMinutes() > 0.0);

        // Deployment Rework Rate must be 20.0%
        assertEquals(20.0, res.getDeploymentReworkRatePct(), 0.1);

        // Trend data must be populated dynamically for 7 days
        assertNotNull(res.getTrendData());
        assertEquals(7, res.getTrendData().size());
    }

    @Test
    @DisplayName("Verify DORA calculation handles empty deployment database gracefully")
    void testEmptyDeploymentDataHandling() {
        deploymentRepository.deleteAll();
        rollbackEventRepository.deleteAll();

        DoraMetricsResponse res = doraMetricsService.getDoraMetrics("daily");

        assertNotNull(res);
        assertEquals(0L, res.getTotalDeployments());
        assertEquals(0.0, res.getChangeFailureRatePct());
        assertEquals(0.0, res.getDeploymentReworkRatePct());
    }
}
