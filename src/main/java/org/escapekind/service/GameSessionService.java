package org.escapekind.service;

import org.escapekind.dto.AdminStatsDTO;
import org.escapekind.dto.RankingEntryDTO;
import org.escapekind.dto.SessionFinishResponseDTO;
import org.escapekind.dto.SessionHistoryDTO;
import org.escapekind.dto.SessionSummaryDTO;
import org.escapekind.exception.SessionNotFoundException;
import org.escapekind.model.GameSession;
import org.escapekind.repository.GameSessionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class GameSessionService {

    /** Maximum length of a public nickname. */
    private static final int NICKNAME_MAX_LENGTH = 20;

    /** Ranking size when the caller omits the limit. */
    private static final int DEFAULT_RANKING_LIMIT = 10;

    /** Upper bound on the number of public ranking entries. */
    private static final int MAX_RANKING_LIMIT = 50;

    /** Maximum number of sessions on a history page. */
    private static final int MAX_PAGE_SIZE = 100;

    /** The dashboard marks older unfinished sessions as abandoned. */
    static final Duration IN_PROGRESS_TIMEOUT = Duration.ofMinutes(30);

    /**
     * Allow letters, numbers, spaces, periods, underscores and hyphens in public
     * nicknames.
     */
    private static final Pattern NICKNAME_ALLOWED = Pattern.compile("[^\\p{L}\\p{N} ._-]");

    /**
     * Screen public nicknames for a small set of abusive or reserved terms.
     * Administrators can review the session history for cases this filter misses.
     */
    private static final List<String> BLOCKED_TERMS = List.of(
            "admin", "administrador", "root", "escapekind",
            "idiota", "burro", "estupido", "otario", "cabrao", "merda",
            "gordo", "gorda", "paneleiro", "puta", "foda", "caralho"
    );

    private final GameSessionRepository sessionRepository;

    public GameSessionService(GameSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    /** Start a session with the default nickname. */
    public GameSession createSession() {
        return createSession(null);
    }

    /**
     * Start a game without requiring an account. The server issues a session ID and
     * stores the sanitized nickname for display.
     */
    public GameSession createSession(String rawNickname) {
        GameSession session = new GameSession();
        session.setPlayerNickname(sanitizeNickname(rawNickname));
        return sessionRepository.save(session);
    }

    public GameSession getSessionById(UUID id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new SessionNotFoundException(id));
    }

    public GameSession save(GameSession session) {
        return sessionRepository.save(session);
    }

    public SessionFinishResponseDTO finishSession(UUID id) {
        GameSession session = getSessionById(id);

        if (!"IN_PROGRESS".equals(session.getFinalReached())) {
            return new SessionFinishResponseDTO(
                    session.getId(),
                    session.getSafeSupportScore(),
                    session.getFinalReached(),
                    session.getEndedAt(),
                    "Session has already ended."
            );
        }

        session.setEndedAt(LocalDateTime.now());
        session.setFinalReached(resolveFinal(session.getSafeSupportScore()));
        GameSession saved = sessionRepository.save(session);

        return new SessionFinishResponseDTO(
                saved.getId(),
                saved.getSafeSupportScore(),
                saved.getFinalReached(),
                saved.getEndedAt(),
                "Session ended."
        );
    }

    public String resolveFinal(int totalScore) {
        if (totalScore >= 7) return "POSITIVE";
        if (totalScore >= 3) return "NEUTRAL";
        return "NEGATIVE";
    }

    /**
     * Remove disallowed characters, normalize spaces and limit the nickname length. Blank
     * or blocked values fall back to the default nickname so the player can continue.
     */
    public String sanitizeNickname(String rawNickname) {
        if (rawNickname == null) {
            return GameSession.DEFAULT_NICKNAME;
        }

        String cleaned = NICKNAME_ALLOWED.matcher(rawNickname).replaceAll("")
                .replaceAll("\\s+", " ")
                .trim();

        if (cleaned.isEmpty()) {
            return GameSession.DEFAULT_NICKNAME;
        }

        if (cleaned.length() > NICKNAME_MAX_LENGTH) {
            cleaned = cleaned.substring(0, NICKNAME_MAX_LENGTH).trim();
        }

        if (containsBlockedTerm(cleaned)) {
            return GameSession.DEFAULT_NICKNAME;
        }

        return cleaned;
    }

    /** Ignore case and diacritics when checking a nickname against the blocklist. */
    private boolean containsBlockedTerm(String nickname) {
        String folded = Normalizer.normalize(nickname, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return BLOCKED_TERMS.stream().anyMatch(folded::contains);
    }

    /** Use the default nickname for older sessions that predate the nickname column. */
    private String displayNickname(GameSession session) {
        String nickname = session.getPlayerNickname();
        return (nickname == null || nickname.isBlank())
                ? GameSession.DEFAULT_NICKNAME
                : nickname;
    }

    /**
     * Rank completed sessions by descending score, breaking ties by earliest start time.
     * Missing or nonpositive limits use the default. Larger limits are capped.
     */
    @Transactional(readOnly = true)
    public List<RankingEntryDTO> getRanking(Integer limit) {
        int effectiveLimit = (limit == null || limit <= 0) ? DEFAULT_RANKING_LIMIT : limit;
        effectiveLimit = Math.min(effectiveLimit, MAX_RANKING_LIMIT);

        Pageable pageable = PageRequest.of(0, effectiveLimit);
        List<GameSession> sessions = sessionRepository.findRanking(pageable);

        List<RankingEntryDTO> ranking = new ArrayList<>(sessions.size());
        int position = 1;
        for (GameSession session : sessions) {
            ranking.add(new RankingEntryDTO(
                    position++,
                    displayNickname(session),
                    session.getSafeSupportScore() != null ? session.getSafeSupportScore() : 0,
                    session.getFinalReached(),
                    session.getDurationSeconds(),
                    session.getStartedAt()
            ));
        }
        return ranking;
    }

    /**
     * Return a page of sessions in reverse start order, including unfinished games. Fetch
     * event counts for the page in one aggregate query.
     */
    @Transactional(readOnly = true)
    public SessionHistoryDTO getHistory(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);

        Page<GameSession> sessionPage =
                sessionRepository.findAllByOrderByStartedAtDesc(PageRequest.of(safePage, safeSize));

        List<UUID> ids = sessionPage.getContent().stream()
                .map(GameSession::getId)
                .collect(Collectors.toList());

        Map<UUID, Long> eventCounts = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : sessionRepository.countEventsBySessionIds(ids)) {
                eventCounts.put((UUID) row[0], (Long) row[1]);
            }
        }

        List<SessionSummaryDTO> summaries = sessionPage.getContent().stream()
                .map(s -> new SessionSummaryDTO(
                        s.getId(),
                        displayNickname(s),
                        s.getStartedAt(),
                        s.getEndedAt(),
                        s.getDurationSeconds(),
                        s.getSafeSupportScore(),
                        displayStatus(s, LocalDateTime.now()),
                        eventCounts.getOrDefault(s.getId(), 0L)
                ))
                .collect(Collectors.toList());

        return new SessionHistoryDTO(
                summaries,
                sessionPage.getNumber(),
                sessionPage.getSize(),
                sessionPage.getTotalElements(),
                sessionPage.getTotalPages()
        );
    }

    public AdminStatsDTO getStats() {
        long total = sessionRepository.count();
        List<GameSession> sessions = sessionRepository.findAll();
        long completed = sessions.stream()
                .filter(s -> !"IN_PROGRESS".equals(s.getFinalReached()))
                .count();
        Double avg = sessionRepository.averageSafeSupportScore();

        Map<String, Long> distribution = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (GameSession session : sessions) {
            distribution.merge(displayStatus(session, now), 1L, Long::sum);
        }

        return new AdminStatsDTO(total, completed, avg != null ? avg : 0.0, distribution);
    }

    /**
     * Classify stale sessions for the dashboard only. The stored state stays IN_PROGRESS
     * so players can still finish.
     */
    String displayStatus(GameSession session, LocalDateTime now) {
        if (!"IN_PROGRESS".equals(session.getFinalReached())) {
            return session.getFinalReached();
        }
        if (session.getStartedAt() != null
                && session.getStartedAt().isBefore(now.minus(IN_PROGRESS_TIMEOUT))) {
            return "ABANDONED";
        }
        return "IN_PROGRESS";
    }
}
