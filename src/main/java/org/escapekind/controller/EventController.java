package org.escapekind.controller;

import org.escapekind.dto.EventRequestDTO;
import org.escapekind.dto.EventResponseDTO;
import org.escapekind.service.GameEventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
@CrossOrigin(origins = "*")
public class EventController {

    private final GameEventService eventService;

    public EventController(GameEventService eventService) {
        this.eventService = eventService;
    }

    /**
     * Record a choice for the supplied session and story node. Return the updated score
     * and session state.
     */
    @PostMapping
    public ResponseEntity<EventResponseDTO> registerEvent(@Valid @RequestBody EventRequestDTO request) {
        EventResponseDTO response = eventService.processAndSaveEvent(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
