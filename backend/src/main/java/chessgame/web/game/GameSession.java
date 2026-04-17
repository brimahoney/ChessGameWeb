package chessgame.web.game;

import chessgame.engine.ChessAI;
import chessgame.engine.MovesCalculator;
import chessgame.model.*;
import chessgame.web.dto.GameStateDto;
import chessgame.web.dto.PieceDto;

import java.util.*;
import java.util.function.Consumer;

/**
 * Manages a single chess game instance (board state, move execution, AI).
 * Thread-safe: all public methods synchronize on 'this'.
 * AI moves run on a daemon thread and deliver results via onStateChange callback.
 */
public class GameSession
{
    private final String gameId;
    private BoardSquare[][] board;
    private final Map<Position, BoardSquare> squaresMap = new HashMap<>();
    private Squad whiteSquad;
    private Squad blackSquad;
    private TeamColor turn;
    private Position enPassantTarget;
    private boolean gameOver;
    private int halfMoveClock;
    private final List<String> moveHistory = new ArrayList<>();
    private String pendingMoveNotation;
    private int[] lastMove = null;   // [fromFile, fromRank, toFile, toRank]

    // Current status — updated in checkGameState()
    private String currentStatus  = "ACTIVE";
    private String currentMessage = "";

    private final TeamColor aiColor;
    private final ChessAI.Difficulty aiDifficulty;

    private Consumer<GameStateDto> onStateChange;

    public GameSession(String gameId, TeamColor aiColor, ChessAI.Difficulty aiDifficulty)
    {
        this.gameId      = gameId;
        this.aiColor     = aiColor;
        this.aiDifficulty = aiDifficulty;
        initBoard();
    }

    public String getGameId() { return gameId; }

    public void setOnStateChange(Consumer<GameStateDto> callback) { this.onStateChange = callback; }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /** Returns the initial state; also triggers AI if it moves first. */
    public synchronized GameStateDto start()
    {
        if (!gameOver && aiColor != null && turn == aiColor)
            triggerAI();
        return buildState();
    }

    /** Attempts to apply the requested move; returns the resulting state. */
    public synchronized GameStateDto makeMove(int fromFile, int fromRank,
                                              int toFile, int toRank, Piece promotion)
    {
        if (gameOver) return buildState();

        Position from = new Position(fromFile, fromRank);
        Position to   = new Position(toFile,   toRank);

        BoardSquare fromSq = squaresMap.get(from);
        BoardSquare toSq   = squaresMap.get(to);
        if (fromSq == null || toSq == null || !fromSq.isOccupied()) return buildState();

        ChessPiece piece = fromSq.getCurrentPiece();
        if (piece.getColor() != turn || !piece.isAllowedMove(to)) return buildState();

        executeMove(piece, fromSq, toSq, promotion);
        return buildState();
    }

    // -------------------------------------------------------------------------
    // Board initialisation
    // -------------------------------------------------------------------------

    private void initBoard()
    {
        board = new BoardSquare[8][8];
        squaresMap.clear();
        for (int f = 0; f < 8; f++)
            for (int r = 0; r < 8; r++)
            {
                Position p = new Position(f, r);
                TeamColor color = (f + r) % 2 == 0 ? TeamColor.WHITE : TeamColor.BLACK;
                BoardSquare sq = new BoardSquare(color, p);
                board[f][r] = sq;
                squaresMap.put(p, sq);
            }

        whiteSquad = new Squad(TeamColor.WHITE);
        blackSquad = new Squad(TeamColor.BLACK);
        placePieces(whiteSquad);
        placePieces(blackSquad);

        turn           = TeamColor.WHITE;
        gameOver       = false;
        halfMoveClock  = 0;
        enPassantTarget = null;
        pendingMoveNotation = null;
        currentStatus  = "ACTIVE";
        currentMessage = "";

        calculateSquadMoves(whiteSquad);
        calculateSquadMoves(blackSquad);
    }

    private void placePieces(Squad squad)
    {
        for (ChessPiece piece : squad.getSquad())
        {
            BoardSquare sq = squaresMap.get(piece.getPosition());
            if (sq != null) sq.setCurrentPiece(piece);
        }
    }

    // -------------------------------------------------------------------------
    // Move execution
    // -------------------------------------------------------------------------

    private void executeMove(ChessPiece piece, BoardSquare from, BoardSquare to, Piece promotion)
    {
        lastMove = new int[]{ from.getPosition().getX(), from.getPosition().getY(),
                              to.getPosition().getX(),   to.getPosition().getY() };
        enPassantTarget = null;
        Piece originalType = piece.getType();
        boolean isEnPassant = originalType == Piece.PAWN
                && from.getPosition().getX() != to.getPosition().getX()
                && !to.isOccupied();
        boolean isCapture = to.isOccupied() || isEnPassant;

        if (originalType == Piece.PAWN || isCapture) halfMoveClock = 0;
        else halfMoveClock++;

        // Castling
        if (originalType == Piece.KING &&
            Math.abs(to.getPosition().getX() - from.getPosition().getX()) == 2)
        {
            executeCastling(piece, from, to);
            return;
        }

        // En passant capture
        if (isEnPassant)
        {
            BoardSquare cap = squaresMap.get(
                    new Position(to.getPosition().getX(), from.getPosition().getY()));
            if (cap != null) cap.setCurrentPiece(null);
        }

        from.setCurrentPiece(null);
        to.setCurrentPiece(piece);
        if (piece.isFirstMove()) piece.setMoved();

        // En passant target for next turn
        if (originalType == Piece.PAWN &&
            Math.abs(to.getPosition().getY() - from.getPosition().getY()) == 2)
        {
            int midY = (from.getPosition().getY() + to.getPosition().getY()) / 2;
            enPassantTarget = new Position(to.getPosition().getX(), midY);
        }

        // Promotion
        int promoRank = piece.getColor() == TeamColor.WHITE ? 7 : 0;
        if (originalType == Piece.PAWN && to.getPosition().getY() == promoRank)
        {
            Piece promoteType = promotion != null ? promotion : Piece.QUEEN;
            piece.promote(promoteType);
            pendingMoveNotation = buildNotation(Piece.PAWN, from.getPosition(),
                    to.getPosition(), isCapture, isEnPassant, promoteType);
        }
        else
        {
            pendingMoveNotation = buildNotation(originalType, from.getPosition(),
                    to.getPosition(), isCapture, isEnPassant, null);
        }

        endTurn();
    }

    private void executeCastling(ChessPiece king, BoardSquare kingFrom, BoardSquare kingTo)
    {
        int y = kingFrom.getPosition().getY();
        boolean kingside = kingTo.getPosition().getX() == 6;
        BoardSquare rookFrom = squaresMap.get(new Position(kingside ? 7 : 0, y));
        BoardSquare rookTo   = squaresMap.get(new Position(kingside ? 5 : 3, y));
        ChessPiece rook = rookFrom.getCurrentPiece();

        kingFrom.setCurrentPiece(null);
        kingTo.setCurrentPiece(king);
        king.setMoved();
        rookFrom.setCurrentPiece(null);
        rookTo.setCurrentPiece(rook);
        rook.setMoved();

        pendingMoveNotation = kingside ? "O-O" : "O-O-O";
        endTurn();
    }

    private void endTurn()
    {
        turn = turn == TeamColor.WHITE ? TeamColor.BLACK : TeamColor.WHITE;
        Squad squad = turn == TeamColor.WHITE ? whiteSquad : blackSquad;
        Squad enemy = turn == TeamColor.WHITE ? blackSquad : whiteSquad;
        calculateSquadMoves(enemy);
        calculateSquadMoves(squad);
        checkGameState(squad, enemy);
        if (!gameOver && aiColor != null && turn == aiColor)
            triggerAI();
    }

    // -------------------------------------------------------------------------
    // AI
    // -------------------------------------------------------------------------

    private void triggerAI()
    {
        int[][] boardSnap   = ChessAI.snapshot(board);
        boolean[][] moved   = ChessAI.movedSnapshot(board);
        int epFile = enPassantTarget != null ? enPassantTarget.getX() : -1;
        int epRank = enPassantTarget != null ? enPassantTarget.getY() : -1;
        boolean aiIsWhite   = aiColor == TeamColor.WHITE;
        ChessAI.Difficulty diff = aiDifficulty;

        Thread t = new Thread(() ->
        {
            int[] mv = ChessAI.search(boardSnap, moved, epFile, epRank, aiIsWhite, diff);
            if (mv == null) return;

            GameStateDto state;
            synchronized (GameSession.this)
            {
                if (gameOver) return;
                BoardSquare from = squaresMap.get(new Position(mv[0], mv[1]));
                BoardSquare to   = squaresMap.get(new Position(mv[2], mv[3]));
                if (from == null || to == null || !from.isOccupied()) return;
                ChessPiece piece = from.getCurrentPiece();
                if (piece.getColor() != aiColor) return;
                Piece promo = mv[4] != 0 ? Piece.values()[mv[4] - 1] : null;
                executeMove(piece, from, to, promo);
                state = buildState();
            }
            if (onStateChange != null) onStateChange.accept(state);
        });
        t.setDaemon(true);
        t.start();
    }

    // -------------------------------------------------------------------------
    // Game-state checks
    // -------------------------------------------------------------------------

    private void checkGameState(Squad squad, Squad enemy)
    {
        int totalMoves = 0;
        for (ChessPiece p : squad.getSquad())
            if (p.isAlive() && p.getAllowedMoves() != null)
                totalMoves += p.getAllowedMoves().size();

        ChessPiece king = null;
        for (ChessPiece p : squad.getSquad())
            if (p.isAlive() && p.getType() == Piece.KING) { king = p; break; }

        boolean inCheck = king != null && MovesCalculator.isInCheck(king, enemy.getSquad());
        boolean isMate  = totalMoves == 0 && inCheck;

        if (pendingMoveNotation != null)
        {
            String suffix = isMate ? "#" : inCheck ? "+" : "";
            moveHistory.add(pendingMoveNotation + suffix);
            pendingMoveNotation = null;
        }

        if (totalMoves == 0 && inCheck)
        {
            gameOver = true;
            currentStatus  = "CHECKMATE";
            currentMessage = enemy.getColor().getColorName() + " wins by checkmate!";
        }
        else if (totalMoves == 0)
        {
            gameOver = true;
            currentStatus  = "STALEMATE";
            currentMessage = "Stalemate — it's a draw!";
        }
        else if (halfMoveClock >= 100)
        {
            gameOver = true;
            currentStatus  = "DRAW";
            currentMessage = "Draw — fifty-move rule";
        }
        else if (isInsufficientMaterial())
        {
            gameOver = true;
            currentStatus  = "DRAW";
            currentMessage = "Draw — insufficient material";
        }
        else if (inCheck)
        {
            currentStatus  = "CHECK";
            currentMessage = "Check!";
        }
        else
        {
            currentStatus  = "ACTIVE";
            currentMessage = "";
        }
    }

    private boolean isInsufficientMaterial()
    {
        int wCount = 0, bCount = 0;
        ChessPiece wb = null, bb = null;
        boolean wHeavy = false, bHeavy = false;
        for (ChessPiece p : whiteSquad.getSquad())
        {
            if (!p.isAlive()) continue;
            wCount++;
            if (p.getType() == Piece.BISHOP) wb = p;
            if (p.getType() == Piece.QUEEN || p.getType() == Piece.ROOK || p.getType() == Piece.PAWN) wHeavy = true;
        }
        for (ChessPiece p : blackSquad.getSquad())
        {
            if (!p.isAlive()) continue;
            bCount++;
            if (p.getType() == Piece.BISHOP) bb = p;
            if (p.getType() == Piece.QUEEN || p.getType() == Piece.ROOK || p.getType() == Piece.PAWN) bHeavy = true;
        }
        if (wHeavy || bHeavy) return false;
        if (wCount == 1 && bCount == 1) return true;
        if (wCount == 1 && bCount == 2) return true;
        if (bCount == 1 && wCount == 2) return true;
        if (wCount == 2 && bCount == 2 && wb != null && bb != null)
        {
            int ws = (wb.getPosition().getX() + wb.getPosition().getY()) % 2;
            int bs = (bb.getPosition().getX() + bb.getPosition().getY()) % 2;
            return ws == bs;
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Move calculation / legality
    // -------------------------------------------------------------------------

    private void calculateSquadMoves(Squad squad)
    {
        Squad enemy = squad.getColor() == TeamColor.WHITE ? blackSquad : whiteSquad;
        for (ChessPiece p : squad.getSquad())
            p.setAllowedMoves(new MovesCalculator(p, board, enemy.getSquad(), enPassantTarget).calculate());
        filterMovesForCheck(squad, enemy);
    }

    private void filterMovesForCheck(Squad squad, Squad enemy)
    {
        ChessPiece king = null;
        for (ChessPiece p : squad.getSquad())
            if (p.isAlive() && p.getType() == Piece.KING) { king = p; break; }
        if (king == null) return;

        for (ChessPiece piece : squad.getSquad())
        {
            if (!piece.isAlive()) continue;
            Set<Position> legal = new HashSet<>();
            for (Position to : piece.getAllowedMoves())
                if (!leavesKingInCheck(piece, to, king, enemy.getSquad()))
                    legal.add(to);
            piece.setAllowedMoves(legal);
        }
    }

    private boolean leavesKingInCheck(ChessPiece piece, Position to,
                                       ChessPiece king, ChessPiece[] enemies)
    {
        Position from = piece.getPosition();
        int fx = from.getX(), fy = from.getY(), tx = to.getX(), ty = to.getY();
        boolean isEP = piece.getType() == Piece.PAWN && fx != tx && !board[tx][ty].isOccupied();
        int epx = tx, epy = fy;

        ChessPiece sf = board[fx][fy].getCurrentPiece();
        ChessPiece st = board[tx][ty].getCurrentPiece();
        ChessPiece se = isEP ? board[epx][epy].getCurrentPiece() : null;

        board[fx][fy].setCurrentPieceDirect(null);
        board[tx][ty].setCurrentPieceDirect(piece);
        if (isEP) board[epx][epy].setCurrentPieceDirect(null);

        Position kingPos = piece.getType() == Piece.KING ? to : king.getPosition();
        boolean inCheck = isKingAttackedDirect(kingPos, enemies);

        if (!inCheck && piece.getType() == Piece.KING && Math.abs(tx - fx) == 2)
        {
            int transitX = fx + Integer.signum(tx - fx);
            board[tx][ty].setCurrentPieceDirect(null);
            board[transitX][fy].setCurrentPieceDirect(piece);
            inCheck = isKingAttackedDirect(new Position(transitX, fy), enemies);
            board[transitX][fy].setCurrentPieceDirect(null);
            board[tx][ty].setCurrentPieceDirect(piece);
        }

        board[fx][fy].setCurrentPieceDirect(sf);
        board[tx][ty].setCurrentPieceDirect(st);
        if (isEP) board[epx][epy].setCurrentPieceDirect(se);

        return inCheck;
    }

    private boolean isKingAttackedDirect(Position kingPos, ChessPiece[] enemies)
    {
        int kx = kingPos.getX(), ky = kingPos.getY();
        for (ChessPiece enemy : enemies)
        {
            if (!enemy.isAlive()) continue;
            int ex = enemy.getPosition().getX(), ey = enemy.getPosition().getY();
            if (board[ex][ey].getCurrentPiece() != enemy) continue;
            boolean attacks = switch (enemy.getType())
            {
                case PAWN   -> { int dy = enemy.getColor() == TeamColor.WHITE ? 1 : -1; yield ky == ey+dy && (kx == ex-1 || kx == ex+1); }
                case KNIGHT -> { int adx = Math.abs(kx-ex), ady = Math.abs(ky-ey); yield (adx==1&&ady==2)||(adx==2&&ady==1); }
                case KING   -> Math.abs(kx-ex) <= 1 && Math.abs(ky-ey) <= 1;
                case ROOK   -> (kx==ex||ky==ey) && isRayClear(ex,ey,kx,ky);
                case BISHOP -> Math.abs(kx-ex)==Math.abs(ky-ey) && isRayClear(ex,ey,kx,ky);
                case QUEEN  -> (kx==ex||ky==ey||Math.abs(kx-ex)==Math.abs(ky-ey)) && isRayClear(ex,ey,kx,ky);
            };
            if (attacks) return true;
        }
        return false;
    }

    private boolean isRayClear(int fx, int fy, int tx, int ty)
    {
        int dx = Integer.signum(tx-fx), dy = Integer.signum(ty-fy);
        int x = fx+dx, y = fy+dy;
        while (x != tx || y != ty) { if (board[x][y].isOccupied()) return false; x+=dx; y+=dy; }
        return true;
    }

    // -------------------------------------------------------------------------
    // State serialisation
    // -------------------------------------------------------------------------

    public synchronized GameStateDto buildState()
    {
        PieceDto[][] boardDto = new PieceDto[8][8];
        for (int f = 0; f < 8; f++)
            for (int r = 0; r < 8; r++)
                if (board[f][r].isOccupied())
                {
                    ChessPiece p = board[f][r].getCurrentPiece();
                    boardDto[f][r] = new PieceDto(p.getType().name(), p.getColor().name());
                }

        Map<String, List<String>> allowed = new HashMap<>();
        Squad active = turn == TeamColor.WHITE ? whiteSquad : blackSquad;
        if (!gameOver)
            for (ChessPiece p : active.getSquad())
            {
                if (!p.isAlive() || p.getAllowedMoves() == null || p.getAllowedMoves().isEmpty()) continue;
                String key = p.getPosition().getX() + "," + p.getPosition().getY();
                List<String> targets = new ArrayList<>();
                for (Position t : p.getAllowedMoves())
                    targets.add(t.getX() + "," + t.getY());
                allowed.put(key, targets);
            }

        return new GameStateDto(gameId, boardDto, turn.name(), currentStatus,
                currentMessage, new ArrayList<>(moveHistory), allowed, lastMove);
    }

    // -------------------------------------------------------------------------
    // Notation helpers
    // -------------------------------------------------------------------------

    private String buildNotation(Piece type, Position from, Position to,
                                  boolean isCapture, boolean isEP, Piece promotedTo)
    {
        StringBuilder sb = new StringBuilder();
        if (type == Piece.PAWN)
        {
            if (isCapture) sb.append(from.getFile()).append('x');
            sb.append(to.getFile()).append(to.getRank());
            if (promotedTo != null) sb.append('=').append(pieceChar(promotedTo));
            if (isEP) sb.append(" e.p.");
        }
        else
        {
            sb.append(pieceChar(type));
            if (isCapture) sb.append('x');
            sb.append(to.getFile()).append(to.getRank());
        }
        return sb.toString();
    }

    private char pieceChar(Piece type)
    {
        return switch (type)
        {
            case KING -> 'K'; case QUEEN -> 'Q'; case ROOK -> 'R';
            case BISHOP -> 'B'; case KNIGHT -> 'N'; default -> '?';
        };
    }
}
