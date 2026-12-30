package org.escapekind.service;

import org.escapekind.dto.EventRequestDTO;
import org.escapekind.dto.EventResponseDTO;
import org.escapekind.model.GameEvent;
import org.escapekind.model.GameSession;
import org.escapekind.repository.GameEventRepository;
import org.springframework.stereotype.Service;

@Service
public class GameEventService {

    private final GameEventRepository eventRepository;
    private final GameSessionService sessionService;

    public GameEventService(GameEventRepository eventRepository, GameSessionService sessionService) {
        this.eventRepository = eventRepository;
        this.sessionService = sessionService;
    }

    public EventResponseDTO processAndSaveEvent(EventRequestDTO request) {
        GameSession session = sessionService.getSessionById(request.sessionId());

        if (!"IN_PROGRESS".equals(session.getFinalReached())) {
            throw new IllegalStateException("Cannot record events after the session has ended.");
        }

        int points = calculatePoints(request.choiceMade());

        GameEvent event = new GameEvent();
        event.setSession(session);
        event.setNodeId(request.nodeId());
        event.setChoiceMade(request.choiceMade());
        event.setEventType(request.eventType());
        event.setPointsAwarded(points);

        GameEvent savedEvent = eventRepository.save(event);

        int newTotal = session.getSafeSupportScore() + points;
        session.setSafeSupportScore(newTotal);
        // Keep accepting events until the player explicitly finishes the session.

        sessionService.save(session);

        return new EventResponseDTO(
                savedEvent.getId(),
                newTotal,
                session.getFinalReached(),
                "Event recorded."
        );
    }

    public int calculatePoints(String choiceMade) {
        if (choiceMade == null) return 0;
        return switch (choiceMade.toUpperCase()) {
            case "DEFEND"  -> 3;
            case "SUPPORT" -> 2;
            case "REPORT"  -> 1;
            default        -> 0;
        };
    }
}
