package org.escapekind.dto;

import java.util.Map;

/** Aggregate session statistics for the administration dashboard. */
public record AdminStatsDTO(
        long totalSessions,
        long completedSessions,
        Double averageScore,
        Map<String, Long> finalDistribution
) {}
