package org.escapekind.repository;

import org.escapekind.model.GameSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface GameSessionRepository extends JpaRepository<GameSession, UUID> {

    /** Count sessions by outcome. Each row contains the outcome and its count. */
    @Query("SELECT s.finalReached, COUNT(s) FROM GameSession s GROUP BY s.finalReached")
    List<Object[]> countByFinalReached();

    /** Return the mean safe support score across completed sessions. */
    @Query("SELECT AVG(s.safeSupportScore) FROM GameSession s WHERE s.finalReached != 'IN_PROGRESS'")
    Double averageSafeSupportScore();

    /**
     * Rank completed sessions by descending score. Earlier starts break ties. The page
     * request limits the result size.
     */
    @Query("SELECT s FROM GameSession s WHERE s.finalReached <> 'IN_PROGRESS' "
         + "ORDER BY s.safeSupportScore DESC, s.startedAt ASC")
    List<GameSession> findRanking(Pageable pageable);

    /** List all sessions, including unfinished games, in reverse start order. */
    Page<GameSession> findAllByOrderByStartedAtDesc(Pageable pageable);

    /** Count events by session ID in one query for the entire history page. */
    @Query("SELECT e.session.id, COUNT(e) FROM GameEvent e "
         + "WHERE e.session.id IN :sessionIds GROUP BY e.session.id")
    List<Object[]> countEventsBySessionIds(List<UUID> sessionIds);
}
