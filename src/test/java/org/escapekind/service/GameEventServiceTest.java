package org.escapekind.service;

import org.escapekind.dto.EventRequestDTO;
import org.escapekind.dto.EventResponseDTO;
import org.escapekind.model.GameEvent;
import org.escapekind.model.GameSession;
import org.escapekind.repository.GameEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Check scoring, accumulation and event handling for open and closed sessions. */
@ExtendWith(MockitoExtension.class)
class GameEventServiceTest {

    @Mock
    private GameEventRepository eventRepository;

    @Mock
    private GameSessionService sessionService;

    @InjectMocks
    private GameEventService gameEventService;

    private GameSession mockSession;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        sessionId = UUID.randomUUID();
        mockSession = new GameSession();
        // Simulate the persistence callback.
        mockSession.setSafeSupportScore(0);
        mockSession.setFinalReached("IN_PROGRESS");
    }

    @Test
    @DisplayName("DEFEND earns three points")
    void calculatePoints_defend_returns3() {
        assertThat(gameEventService.calculatePoints("DEFEND")).isEqualTo(3);
    }

    @Test
    @DisplayName("SUPPORT earns two points")
    void calculatePoints_support_returns2() {
        assertThat(gameEventService.calculatePoints("SUPPORT")).isEqualTo(2);
    }

    @Test
    @DisplayName("REPORT earns one point")
    void calculatePoints_report_returns1() {
        assertThat(gameEventService.calculatePoints("REPORT")).isEqualTo(1);
    }

    @Test
    @DisplayName("IGNORE earns no points")
    void calculatePoints_ignore_returns0() {
        assertThat(gameEventService.calculatePoints("IGNORE")).isEqualTo(0);
    }

    @Test
    @DisplayName("Unknown choices earn no points")
    void calculatePoints_unknown_returns0() {
        assertThat(gameEventService.calculatePoints("ANYTHING")).isEqualTo(0);
        assertThat(gameEventService.calculatePoints(null)).isEqualTo(0);
    }

    @Test
    @DisplayName("Choice matching ignores case")
    void calculatePoints_caseInsensitive() {
        assertThat(gameEventService.calculatePoints("defend")).isEqualTo(3);
        assertThat(gameEventService.calculatePoints("Defend")).isEqualTo(3);
        assertThat(gameEventService.calculatePoints("support")).isEqualTo(2);
    }

    @Test
    @DisplayName("Recording an event adds its points to the running score")
    void processAndSaveEvent_accumulatesScore() {
        mockSession.setSafeSupportScore(2);
        when(sessionService.getSessionById(sessionId)).thenReturn(mockSession);
        GameEvent saved = new GameEvent();
        saved.setPointsAwarded(3);
        // Simulate the database-generated ID.
        try {
            var f = GameEvent.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(saved, 1L);
        } catch (Exception ignored) {}

        when(eventRepository.save(any(GameEvent.class))).thenReturn(saved);
        when(sessionService.save(any(GameSession.class))).thenReturn(mockSession);

        EventRequestDTO req = new EventRequestDTO(sessionId, "c1_s1", "DEFEND", "NARRATIVE_CHOICE");
        EventResponseDTO resp = gameEventService.processAndSaveEvent(req);

        // DEFEND adds three points to the two already earned.
        assertThat(resp.totalScore()).isEqualTo(5);
    }

    @Test
    @DisplayName("A completed session refuses new events")
    void processAndSaveEvent_throwsWhenSessionFinished() {
        mockSession.setFinalReached("POSITIVE");
        when(sessionService.getSessionById(sessionId)).thenReturn(mockSession);

        EventRequestDTO req = new EventRequestDTO(sessionId, "c1_s1", "DEFEND", "NARRATIVE_CHOICE");

        assertThatThrownBy(() -> gameEventService.processAndSaveEvent(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ended");
    }
}
