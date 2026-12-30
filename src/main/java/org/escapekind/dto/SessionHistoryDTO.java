package org.escapekind.dto;

import java.util.List;

/** Session summaries and pagination details for the administration dashboard. */
public record SessionHistoryDTO(
        List<SessionSummaryDTO> sessions,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
