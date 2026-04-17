package chessgame.web.dto;

import java.util.List;
import java.util.Map;

/**
 * Snapshot of the full game state sent to clients over WebSocket.
 *
 * board[file][rank] — file 0=a…7=h, rank 0=rank-1…7=rank-8.
 * null entry = empty square.
 *
 * allowedMoves maps "file,rank" → list of "file,rank" legal destinations
 * for the side whose turn it is.  Lets the frontend highlight legal moves
 * without re-implementing move validation.
 */
public record GameStateDto(
        String gameId,
        PieceDto[][] board,
        String turn,
        String status,
        String message,
        List<String> moveHistory,
        Map<String, List<String>> allowedMoves,
        int[] lastMove   // [fromFile, fromRank, toFile, toRank], null if no move yet
) {}
