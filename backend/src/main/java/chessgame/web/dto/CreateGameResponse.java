package chessgame.web.dto;

public record CreateGameResponse(
        String gameId,
        String playerColor,
        String playerToken,
        GameStateDto initialState
) {}
