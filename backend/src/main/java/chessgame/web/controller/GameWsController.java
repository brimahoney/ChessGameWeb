package chessgame.web.controller;

import chessgame.model.Piece;
import chessgame.web.dto.GameStateDto;
import chessgame.web.dto.MoveRequest;
import chessgame.web.game.GameManager;
import chessgame.web.game.GameSession;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class GameWsController
{
    private final GameManager gameManager;
    private final SimpMessagingTemplate messaging;

    public GameWsController(GameManager gameManager, SimpMessagingTemplate messaging)
    {
        this.gameManager = gameManager;
        this.messaging   = messaging;
    }

    @MessageMapping("/game.move")
    public void handleMove(MoveRequest request)
    {
        GameSession session = gameManager.getSession(request.gameId());
        if (session == null) return;

        Piece promotion = null;
        if (request.promotion() != null && !request.promotion().isBlank())
        {
            try { promotion = Piece.valueOf(request.promotion().toUpperCase()); }
            catch (IllegalArgumentException ignored) {}
        }

        GameStateDto state = session.makeMove(
                request.fromFile(), request.fromRank(),
                request.toFile(),   request.toRank(),
                promotion);

        messaging.convertAndSend("/topic/game/" + request.gameId(), state);
    }
}
