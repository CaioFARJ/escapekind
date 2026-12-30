package org.escapekind.dto;

import jakarta.validation.constraints.Size;

/**
 * Players may supply a nickname for the public ranking. Omitting the request body or
 * leaving the nickname blank selects the default.
 */
public record SessionStartRequestDTO(
        @Size(max = 20, message = "A nickname can contain up to 20 characters.")
        String nickname
) {}
