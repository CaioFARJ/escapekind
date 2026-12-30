package org.escapekind.service;

import org.escapekind.dto.SessionFinishResponseDTO;
import org.escapekind.model.GameSession;
import org.escapekind.repository.GameSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.time.LocalDateTime;
import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Exercise score thresholds, repeated requests to finish a game and dashboard status
 * labels.
 */
@ExtendWith(MockitoExtension.class)
class GameSessionServiceTest {

    @Mock
    private GameSessionRepository sessionRepository;

    @InjectMocks
    private GameSessionService sessionService;

    private UUID sessionId;
    private GameSession session;

    @BeforeEach
    void setUp() {
        sessionId = UUID.randomUUID();
        session = new GameSession();
        session.setSafeSupportScore(0);
        session.setFinalReached("IN_PROGRESS");
    }

    @Test
    @DisplayName("Scores of seven or more give a positive ending")
    void resolveFinal_positive() {
        assertThat(sessionService.resolveFinal(7)).isEqualTo("POSITIVE");
        assertThat(sessionService.resolveFinal(9)).isEqualTo("POSITIVE");
    }

    @Test
    @DisplayName("Scores from three through six give a neutral ending")
    void resolveFinal_neutral() {
        assertThat(sessionService.resolveFinal(3)).isEqualTo("NEUTRAL");
        assertThat(sessionService.resolveFinal(6)).isEqualTo("NEUTRAL");
    }

    @Test
    @DisplayName("Scores below three give a negative ending")
    void resolveFinal_negative() {
        assertThat(sessionService.resolveFinal(0)).isEqualTo("NEGATIVE");
        assertThat(sessionService.resolveFinal(2)).isEqualTo("NEGATIVE");
    }

    @Test
    @DisplayName("Finishing a game records the end time and outcome")
    void finishSession_setsEndedAtAndFinal() {
        session.setSafeSupportScore(8);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(GameSession.class))).thenReturn(session);

        SessionFinishResponseDTO result = sessionService.finishSession(sessionId);

        assertThat(result.finalScore()).isEqualTo(8);
        assertThat(result.finalReached()).isEqualTo("POSITIVE");
        assertThat(result.endedAt()).isNotNull();
    }

    @Test
    @DisplayName("Finishing a completed game leaves it unchanged")
    void finishSession_idempotentIfAlreadyFinished() {
        session.setSafeSupportScore(5);
        session.setFinalReached("NEUTRAL");

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

        SessionFinishResponseDTO result = sessionService.finishSession(sessionId);

        assertThat(result.finalReached()).isEqualTo("NEUTRAL");
        assertThat(result.message()).contains("already ended");
    }

    @Test
    @DisplayName("Looking up an unknown session raises an exception")
    void getSessionById_throwsForUnknownId() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.getSessionById(sessionId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("A recent unfinished game remains in progress")
    void displayStatus_recentSessionIsInProgress() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 8, 27, 12, 0);
        setStartedAt(session, now.minusMinutes(10));

        assertThat(sessionService.displayStatus(session, now)).isEqualTo("IN_PROGRESS");
    }

    @Test
    @DisplayName("The dashboard marks unfinished games older than 30 minutes as abandoned")
    void displayStatus_staleSessionIsAbandoned() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 8, 27, 12, 0);
        setStartedAt(session, now.minusMinutes(31));

        assertThat(sessionService.displayStatus(session, now)).isEqualTo("ABANDONED");
    }

    @Test
    @DisplayName("Completed games retain their ending")
    void displayStatus_completedSessionKeepsFinal() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 8, 27, 12, 0);
        setStartedAt(session, now.minusHours(2));
        session.setFinalReached("POSITIVE");

        assertThat(sessionService.displayStatus(session, now)).isEqualTo("POSITIVE");
    }

    private void setStartedAt(GameSession target, LocalDateTime value) throws Exception {
        Field field = GameSession.class.getDeclaredField("startedAt");
        field.setAccessible(true);
        field.set(target, value);
    }
}
