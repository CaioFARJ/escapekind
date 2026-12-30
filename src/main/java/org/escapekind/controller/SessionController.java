package org.escapekind.controller;

import org.escapekind.dto.AdminStatsDTO;
import org.escapekind.dto.RankingEntryDTO;
import org.escapekind.dto.SessionFinishResponseDTO;
import org.escapekind.dto.SessionHistoryDTO;
import org.escapekind.dto.SessionResponseDTO;
import org.escapekind.dto.SessionStartRequestDTO;
import org.escapekind.dto.SessionStateDTO;
import org.escapekind.model.GameSession;
import org.escapekind.service.GameSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class SessionController {

    private final GameSessionService sessionService;

    public SessionController(GameSessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Start an anonymous game with an optional nickname. The client keeps the returned
     * UUID for later requests.
     */
    @PostMapping("/api/sessions")
    public ResponseEntity<SessionResponseDTO> createSession(
            @Valid @RequestBody(required = false) SessionStartRequestDTO request) {

        String nickname = (request != null) ? request.nickname() : null;
        GameSession session = sessionService.createSession(nickname);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new SessionResponseDTO(
                        session.getId(),
                        session.getPlayerNickname(),
                        "Session created."));
    }

    /** Record the end time, calculate the outcome and save the completed game. */
    @PostMapping("/api/sessions/{id}/finish")
    public ResponseEntity<SessionFinishResponseDTO> finishSession(@PathVariable UUID id) {
        SessionFinishResponseDTO result = sessionService.finishSession(id);
        return ResponseEntity.ok(result);
    }

    /** Check the saved session before resuming. Unknown IDs return HTTP 404. */
    @GetMapping("/api/sessions/{id}")
    public ResponseEntity<SessionStateDTO> getSession(@PathVariable UUID id) {
        GameSession session = sessionService.getSessionById(id);
        return ResponseEntity.ok(new SessionStateDTO(
                session.getId(),
                session.getPlayerNickname(),
                session.getSafeSupportScore(),
                session.getFinalReached(),
                session.getStartedAt()
        ));
    }

    /**
     * List completed games by descending score without disclosing session IDs. The
     * earlier start wins a tie.
     */
    @GetMapping("/api/ranking")
    public ResponseEntity<List<RankingEntryDTO>> getRanking(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {
        return ResponseEntity.ok(sessionService.getRanking(limit));
    }

    /** Return aggregate statistics to authenticated administrators. */
    @GetMapping("/api/admin/stats")
    public ResponseEntity<AdminStatsDTO> getStats() {
        return ResponseEntity.ok(sessionService.getStats());
    }

    /** Show administrators the most recent sessions first, including unfinished games. */
    @GetMapping("/api/admin/sessions")
    public ResponseEntity<SessionHistoryDTO> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(sessionService.getHistory(page, size));
    }
}
