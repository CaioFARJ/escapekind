package org.escapekind.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** A single entry in the session history available to administrators. */
public record SessionSummaryDTO(
        UUID id,
        String nickname,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        Long durationSeconds,
        Integer safeSupportScore,
        String finalReached,
        long eventCount
) {}
