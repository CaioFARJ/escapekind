package org.escapekind.service;

import org.escapekind.repository.GameEventRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Evidence affects the story in chapter three. Only the three bystander decisions
 * contribute to the safe support score, which ranges from zero to nine.
 */
@ExtendWith(MockitoExtension.class)
class GameEventPuzzleTest {

    @Mock
    private GameEventRepository eventRepository;

    @Mock
    private GameSessionService sessionService;

    @InjectMocks
    private GameEventService eventService;

    @Test
    @DisplayName("Puzzle attempts earn no points for any outcome")
    void puzzleAttemptsEarnNoPoints() {
        assertThat(eventService.calculatePoints("EVIDENCE_FORTE")).isZero();
        assertThat(eventService.calculatePoints("EVIDENCE_FRACA")).isZero();
        assertThat(eventService.calculatePoints("EVIDENCE_NENHUMA")).isZero();
    }

    @Test
    @DisplayName("Listing individual evidence items leaves the score unchanged")
    void evidenceDetailsEarnNoPoints() {
        assertThat(eventService.calculatePoints("EVIDENCE_FORTE|ev_papel,ev_captura")).isZero();
        assertThat(eventService.calculatePoints("EVIDENCE_FRACA|ev_inveja")).isZero();
        assertThat(eventService.calculatePoints("EVIDENCE_NENHUMA|")).isZero();
    }

    @Test
    @DisplayName("Scene transitions earn no points")
    void transitionsEarnNoPoints() {
        assertThat(eventService.calculatePoints("CONTINUE")).isZero();
    }

    @Test
    @DisplayName("Bystander choices keep their original point values")
    void bystanderChoicesKeepTheirScores() {
        assertThat(eventService.calculatePoints("DEFEND")).isEqualTo(3);
        assertThat(eventService.calculatePoints("SUPPORT")).isEqualTo(2);
        assertThat(eventService.calculatePoints("REPORT")).isEqualTo(1);
        assertThat(eventService.calculatePoints("IGNORE")).isZero();
    }

    @Test
    @DisplayName("Three defensive choices earn the maximum of nine points")
    void maximumScoreIsNine() {
        int maximo = eventService.calculatePoints("DEFEND") * 3;
        assertThat(maximo).isEqualTo(9);
    }
}
