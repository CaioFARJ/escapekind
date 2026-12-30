package org.escapekind.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * The client checks this state before resuming a saved game. Anyone with the session UUID
 * can request it, so treat the UUID as private.
 */
public record SessionStateDTO(
        UUID sessionId,
        String nickname,
        Integer safeSupportScore,
        String finalReached,
        LocalDateTime startedAt
) {}
