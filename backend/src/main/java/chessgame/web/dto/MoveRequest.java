package chessgame.web.dto;

public record MoveRequest(
        String gameId,
        String playerToken,
        int fromFile,
        int fromRank,
        int toFile,
        int toRank,
        String promotion   // null, or piece name e.g. "QUEEN"
) {}
