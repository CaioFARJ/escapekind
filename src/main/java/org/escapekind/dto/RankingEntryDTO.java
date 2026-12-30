package org.escapekind.dto;

import java.time.LocalDateTime;

/** Public result for a completed game. Keep the session UUID out of the ranking. */
public record RankingEntryDTO(
        int position,
        String nickname,
        int safeSupportScore,
        String finalReached,
        Long durationSeconds,
        LocalDateTime startedAt
) {}
