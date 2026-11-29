package com.cloudcart.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaultModeRequest {

    @NotBlank(message = "Mode is required")
    private String mode; // NORMAL, HIGH_LATENCY, HTTP_ERRORS, FAILED_TRANSACTIONS, CPU_PRESSURE, MEMORY_PRESSURE

    private Double errorRate;        // Optional probability override (0.0 to 1.0, e.g. 0.50)
    private Long latencyMs;          // Optional latency delay override (e.g. 2500ms)
    private Integer durationSeconds; // Optional auto-expiration duration in seconds
    private String targetRevision;   // Optional candidate revision or SHA
    private Boolean candidateOnly;   // Whether to restrict injection to candidate pods only
}
