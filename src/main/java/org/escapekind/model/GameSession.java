package org.escapekind.model;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A single game identified by a server-generated UUID. Players may choose a public
 * nickname without creating an account.
 */
@Entity
@Table(name = "game_sessions")
public class GameSession {

    /** Fallback for a missing or rejected nickname. */
    public static final String DEFAULT_NICKNAME = "Anónimo";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Optional nickname shown in the public ranking. */
    @Column(name = "player_nickname", length = 20)
    private String playerNickname;

    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "safe_support_score")
    private Integer safeSupportScore;

    @Column(name = "final_reached")
    private String finalReached;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GameEvent> events = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.startedAt = LocalDateTime.now();
        if (this.safeSupportScore == null) {
            this.safeSupportScore = 0;
        }
        if (this.finalReached == null) {
            this.finalReached = "IN_PROGRESS";
        }
        if (this.playerNickname == null || this.playerNickname.isBlank()) {
            this.playerNickname = DEFAULT_NICKNAME;
        }
    }

    /**
     * Compute the duration in seconds from the timestamps. Unfinished sessions have no
     * duration.
     */
    @Transient
    public Long getDurationSeconds() {
        if (startedAt == null || endedAt == null) return null;
        return Duration.between(startedAt, endedAt).getSeconds();
    }

    public UUID getId() { return id; }

    public String getPlayerNickname() { return playerNickname; }
    public void setPlayerNickname(String playerNickname) { this.playerNickname = playerNickname; }

    public LocalDateTime getStartedAt() { return startedAt; }

    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }

    public Integer getSafeSupportScore() { return safeSupportScore; }
    public void setSafeSupportScore(Integer safeSupportScore) { this.safeSupportScore = safeSupportScore; }

    public String getFinalReached() { return finalReached; }
    public void setFinalReached(String finalReached) { this.finalReached = finalReached; }

    public List<GameEvent> getEvents() { return events; }
    public void setEvents(List<GameEvent> events) { this.events = events; }
}
