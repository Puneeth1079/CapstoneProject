package com.cloudcart;

import com.cloudcart.dto.FaultModeRequest;
import com.cloudcart.dto.FaultModeResponse;
import com.cloudcart.service.interfaces.FaultSimulationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class FaultSimulationServiceTest {

    @Autowired
    private FaultSimulationService faultSimulationService;

    @BeforeEach
    void setUp() {
        faultSimulationService.resetFaultMode();
    }

    @Test
    @DisplayName("Verify Baseline NORMAL fault mode does not trigger faults")
    void testBaselineNormal() {
        FaultModeResponse res = faultSimulationService.getFaultMode();
        assertEquals("NORMAL", res.getActiveMode());
        assertFalse(res.isActive());
        assertFalse(faultSimulationService.shouldFailTransaction());
        assertDoesNotThrow(() -> faultSimulationService.evaluateAndApplyFault());
    }

    @Test
    @DisplayName("Verify HIGH_LATENCY fault mode configuration")
    void testHighLatencyMode() {
        FaultModeResponse res = faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("HIGH_LATENCY")
                .latencyMs(100L) // Fast latency for test
                .candidateOnly(false)
                .build());

        assertEquals("HIGH_LATENCY", res.getActiveMode());
        assertTrue(res.isActive());
        assertEquals(100L, res.getLatencyMs());
    }

    @Test
    @DisplayName("Verify FAILED_TRANSACTIONS forces transaction failure")
    void testFailedTransactionsMode() {
        faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("FAILED_TRANSACTIONS")
                .errorRate(1.0) // 100% failure rate
                .candidateOnly(false)
                .build());

        assertTrue(faultSimulationService.shouldFailTransaction());
    }

    @Test
    @DisplayName("Verify CPU_PRESSURE and MEMORY_PRESSURE safe execution")
    void testResourcePressureModes() {
        faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("CPU_PRESSURE")
                .candidateOnly(false)
                .build());
        assertDoesNotThrow(() -> faultSimulationService.evaluateAndApplyFault());

        faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("MEMORY_PRESSURE")
                .candidateOnly(false)
                .build());
        assertDoesNotThrow(() -> faultSimulationService.evaluateAndApplyFault());
    }

    @Test
    @DisplayName("Verify Reset restores system to baseline NORMAL")
    void testReset() {
        faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("HTTP_ERRORS")
                .errorRate(1.0)
                .candidateOnly(false)
                .build());

        FaultModeResponse reset = faultSimulationService.resetFaultMode();
        assertEquals("NORMAL", reset.getActiveMode());
        assertFalse(reset.isActive());
    }
}
