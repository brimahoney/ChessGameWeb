package chessgame.web.controller;

import chessgame.web.dto.CreateGameRequest;
import chessgame.web.dto.CreateGameResponse;
import chessgame.web.dto.GameStateDto;
import chessgame.web.game.GameManager;
import chessgame.web.game.GameSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/games")
public class GameRestController
{
    private final GameManager gameManager;

    public GameRestController(GameManager gameManager)
    {
        this.gameManager = gameManager;
    }

    @PostMapping
    public CreateGameResponse createGame(@RequestBody CreateGameRequest request)
    {
        return gameManager.createGame(request);
    }

    @GetMapping("/{gameId}/state")
    public GameStateDto getState(@PathVariable String gameId)
    {
        GameSession session = gameManager.getSession(gameId);
        if (session == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return session.buildState();
    }
}
