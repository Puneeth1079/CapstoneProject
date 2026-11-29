package com.gitopscontrolcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraMetricsResponse {

    private String period; // daily, weekly, monthly
    
    // 1. Deployment Frequency
    private Double deploymentFrequency; // per day
    private String deploymentFrequencyRating; // Elite, High, Medium, Low
    
    // 2. Lead Time for Changes
    private Double leadTimeHours;
    private String leadTimeRating;
    
    // 3. Change Failure Rate
    private Double changeFailureRatePct;
    private String changeFailureRateRating;
    
    // 4. Failed Deployment Recovery Time (MTTR)
    private Double failedDeploymentRecoveryTimeMinutes;
    private Double mttrMinutes; // Academic backward compatibility
    private String mttrRating;
    
    // 5. Deployment Rework Rate
    private Double deploymentReworkRatePct;
    private String deploymentReworkRating;

    // Persistent metrics counters
    private Long totalDeployments;
    private Long successfulDeployments;
    private Long failedDeployments;
    private Long rollbackCount;

    private List<Map<String, Object>> trendData;
    private Map<String, Object> historicalTrend;
}
