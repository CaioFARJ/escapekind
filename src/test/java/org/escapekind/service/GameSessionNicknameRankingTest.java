package org.escapekind.service;

import org.escapekind.dto.RankingEntryDTO;
import org.escapekind.model.GameSession;
import org.escapekind.repository.GameSessionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Check nickname handling, ranking order and requested limits independently of the
 * database.
 */
@ExtendWith(MockitoExtension.class)
class GameSessionNicknameRankingTest {

    @Mock
    private GameSessionRepository sessionRepository;

    @InjectMocks
    private GameSessionService sessionService;

    @Test
    @DisplayName("A missing or blank nickname uses the default")
    void missingNicknameUsesDefault() {
        assertThat(sessionService.sanitizeNickname(null)).isEqualTo("Anónimo");
        assertThat(sessionService.sanitizeNickname("")).isEqualTo("Anónimo");
        assertThat(sessionService.sanitizeNickname("     ")).isEqualTo("Anónimo");
    }

    @Test
    @DisplayName("Valid nicknames retain their spelling with normalized spacing")
    void normalizeSpacingInValidNicknames() {
        assertThat(sessionService.sanitizeNickname("Rita")).isEqualTo("Rita");
        assertThat(sessionService.sanitizeNickname("  Joao   Pedro  ")).isEqualTo("Joao Pedro");
        assertThat(sessionService.sanitizeNickname("Ana_92")).isEqualTo("Ana_92");
        assertThat(sessionService.sanitizeNickname("Sofía")).isEqualTo("Sofía");
    }

    @Test
    @DisplayName("Nickname sanitization removes HTML delimiters")
    void removeMarkupDelimiters() {
        assertThat(sessionService.sanitizeNickname("<b>Rita</b>")).isEqualTo("bRitab");
        assertThat(sessionService.sanitizeNickname("<script>alert(1)</script>"))
                .doesNotContain("<", ">", "(", ")");
    }

    @Test
    @DisplayName("Long nicknames are truncated to 20 characters")
    void truncateLongNicknames() {
        String longNickname = "AAAAAAAAAABBBBBBBBBBCCCCC";
        assertThat(sessionService.sanitizeNickname(longNickname)).hasSize(20);
    }

    @Test
    @DisplayName("Blocked nicknames fall back to the default")
    void replaceBlockedNicknames() {
        assertThat(sessionService.sanitizeNickname("admin")).isEqualTo("Anónimo");
        assertThat(sessionService.sanitizeNickname("O Burro do Ze")).isEqualTo("Anónimo");
    }

    @Test
    @DisplayName("The blocklist ignores accents and case")
    void matchBlockedTermsAcrossCaseAndAccents() {
        assertThat(sessionService.sanitizeNickname("ESTÚPIDO")).isEqualTo("Anónimo");
        assertThat(sessionService.sanitizeNickname("estupido")).isEqualTo("Anónimo");
    }

    @Test
    @DisplayName("A new session without a nickname uses the default")
    void createSessionWithDefaultNickname() {
        when(sessionRepository.save(any(GameSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        GameSession session = sessionService.createSession(null);

        assertThat(session.getPlayerNickname()).isEqualTo("Anónimo");
    }

    @Test
    @DisplayName("A new session stores the sanitized nickname")
    void createSessionWithSanitizedNickname() {
        when(sessionRepository.save(any(GameSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        GameSession session = sessionService.createSession("  <i>Rita</i>  ");

        assertThat(session.getPlayerNickname()).isEqualTo("iRitai");
    }

    @Test
    @DisplayName("Ranking positions follow repository order")
    void numberRankingEntriesInOrder() {
        when(sessionRepository.findRanking(any(Pageable.class)))
                .thenReturn(List.of(
                        completedSession("Rita", 9),
                        completedSession("Tiago", 7),
                        completedSession("Anónimo", 4)
                ));

        List<RankingEntryDTO> ranking = sessionService.getRanking(10);

        assertThat(ranking).hasSize(3);
        assertThat(ranking.get(0).position()).isEqualTo(1);
        assertThat(ranking.get(0).nickname()).isEqualTo("Rita");
        assertThat(ranking.get(2).position()).isEqualTo(3);
    }

    @Test
    @DisplayName("An empty ranking returns an empty list")
    void returnAnEmptyRanking() {
        when(sessionRepository.findRanking(any(Pageable.class))).thenReturn(List.of());

        assertThat(sessionService.getRanking(10)).isEmpty();
    }

    @Test
    @DisplayName("Invalid and oversized ranking limits are handled gracefully")
    void handleInvalidRankingLimits() {
        when(sessionRepository.findRanking(any(Pageable.class))).thenReturn(List.of());

        assertThat(sessionService.getRanking(null)).isEmpty();
        assertThat(sessionService.getRanking(0)).isEmpty();
        assertThat(sessionService.getRanking(-5)).isEmpty();
        assertThat(sessionService.getRanking(9999)).isEmpty();
    }

    private GameSession completedSession(String nickname, int score) {
        GameSession session = new GameSession();
        session.setPlayerNickname(nickname);
        session.setSafeSupportScore(score);
        session.setFinalReached(score >= 7 ? "POSITIVE" : "NEUTRAL");
        return session;
    }
}
