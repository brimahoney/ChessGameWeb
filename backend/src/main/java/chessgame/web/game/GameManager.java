package chessgame.web.game;

import chessgame.engine.ChessAI;
import chessgame.model.TeamColor;
import chessgame.web.dto.CreateGameRequest;
import chessgame.web.dto.CreateGameResponse;
import chessgame.web.dto.GameStateDto;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GameManager
{
    private final ConcurrentHashMap<String, GameSession> sessions = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messaging;

    public GameManager(SimpMessagingTemplate messaging)
    {
        this.messaging = messaging;
    }

    public CreateGameResponse createGame(CreateGameRequest request)
    {
        String gameId      = UUID.randomUUID().toString().substring(0, 8);
        String playerToken = UUID.randomUUID().toString().substring(0, 8);

        TeamColor playerColor = "BLACK".equalsIgnoreCase(request.playerColor())
                ? TeamColor.BLACK : TeamColor.WHITE;

        TeamColor aiColor = null;
        ChessAI.Difficulty aiDiff = ChessAI.Difficulty.HARD;

        if (!"HUMAN".equalsIgnoreCase(request.difficulty()))
        {
            // AI plays the opposite color
            aiColor = playerColor == TeamColor.WHITE ? TeamColor.BLACK : TeamColor.WHITE;
            aiDiff  = switch (request.difficulty().toUpperCase())
            {
                case "EASY"   -> ChessAI.Difficulty.EASY;
                case "EXPERT" -> ChessAI.Difficulty.EXPERT;
                default       -> ChessAI.Difficulty.HARD;
            };
        }

        GameSession session = new GameSession(gameId, aiColor, aiDiff);
        session.setOnStateChange(state ->
                messaging.convertAndSend("/topic/game/" + gameId, state));
        sessions.put(gameId, session);

        GameStateDto initial = session.start();
        return new CreateGameResponse(gameId, playerColor.name(), playerToken, initial);
    }

    public GameSession getSession(String gameId)
    {
        return sessions.get(gameId);
    }
}
