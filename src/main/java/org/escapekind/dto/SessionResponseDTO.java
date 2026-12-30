package org.escapekind.dto;

import java.util.UUID;

/**
 * The client uses the session UUID for later requests. The returned nickname is the
 * sanitized value that will appear in the public ranking.
 */
public record SessionResponseDTO(UUID sessionId, String nickname, String message) {}
