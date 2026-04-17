package chessgame.web.dto;

public record CreateGameRequest(
        String difficulty,   // "HUMAN", "EASY", "HARD", "EXPERT"
        String playerColor   // "WHITE", "BLACK"
) {}
