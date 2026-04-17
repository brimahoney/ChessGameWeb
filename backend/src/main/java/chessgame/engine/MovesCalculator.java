package chessgame.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import chessgame.model.BoardSquare;
import chessgame.model.ChessPiece;
import chessgame.model.Piece;
import chessgame.model.Position;
import chessgame.model.TeamColor;

public class MovesCalculator
{
    private static final int[][] CARDINAL = {{ 0, 1}, { 0,-1}, { 1, 0}, {-1, 0}};
    private static final int[][] DIAGONAL = {{ 1, 1}, { 1,-1}, {-1, 1}, {-1,-1}};
    private static final int[][] ALL_DIRS = {{ 0, 1}, { 0,-1}, { 1, 0}, {-1, 0},
                                             { 1, 1}, { 1,-1}, {-1, 1}, {-1,-1}};

    private final ChessPiece piece;
    private final BoardSquare[][] board;
    private final ChessPiece[] enemyPieces;
    private final Position enPassantTarget;

    public MovesCalculator(ChessPiece piece, BoardSquare[][] board,
                           ChessPiece[] enemyPieces, Position enPassantTarget)
    {
        this.piece           = piece;
        this.board           = board;
        this.enemyPieces     = enemyPieces;
        this.enPassantTarget = enPassantTarget;
    }

    public Set<Position> calculate()
    {
        if (!piece.isAlive()) return Collections.emptySet();

        Set<Position> moves = new HashSet<>();
        switch (piece.getType())
        {
            case KING -> {
                for (int[] d : ALL_DIRS) moves.addAll(slidingMoves(d[0], d[1], 1));
                moves.addAll(calculateCastlingMoves());
                moves.removeIf(getEnemyAttackedSquares()::contains);
            }
            case QUEEN  -> { for (int[] d : ALL_DIRS)    moves.addAll(slidingMoves(d[0], d[1], 7)); }
            case ROOK   -> { for (int[] d : CARDINAL)    moves.addAll(slidingMoves(d[0], d[1], 7)); }
            case BISHOP -> { for (int[] d : DIAGONAL)    moves.addAll(slidingMoves(d[0], d[1], 7)); }
            case KNIGHT -> moves.addAll(calculateKnightMoves());
            case PAWN   -> moves.addAll(calculatePawnMoves());
        }
        return moves;
    }

    private Set<Position> slidingMoves(int dx, int dy, int maxSteps)
    {
        Set<Position> moves = new HashSet<>();
        int x = piece.getPosition().getX() + dx;
        int y = piece.getPosition().getY() + dy;
        for (int steps = 0; steps < maxSteps && isValidPosition(x, y); steps++)
        {
            BoardSquare sq = board[x][y];
            if (sq.isOccupied())
            {
                if (!sq.getCurrentPiece().isFriendly(piece)) moves.add(new Position(x, y));
                break;
            }
            moves.add(new Position(x, y));
            x += dx; y += dy;
        }
        return moves;
    }

    private Set<Position> calculateKnightMoves()
    {
        Set<Position> moves = new HashSet<>();
        int x = piece.getPosition().getX(), y = piece.getPosition().getY();
        for (int[] d : new int[][]{{-2,-1},{-2,1},{2,-1},{2,1},{-1,-2},{-1,2},{1,-2},{1,2}})
            moves.add(new Position(x + d[0], y + d[1]));
        moves.removeIf(m -> !isValidPosition(m) ||
                (board[m.getX()][m.getY()].isOccupied() &&
                 board[m.getX()][m.getY()].getCurrentPiece().isFriendly(piece)));
        return moves;
    }

    private Set<Position> calculatePawnMoves()
    {
        Set<Position> moves = new HashSet<>();
        int x = piece.getPosition().getX(), y = piece.getPosition().getY();
        int dy = piece.getColor() == TeamColor.WHITE ? 1 : -1;

        if (isValidPosition(x, y + dy) && !board[x][y + dy].isOccupied())
        {
            moves.add(new Position(x, y + dy));
            if (piece.isFirstMove() && isValidPosition(x, y + 2*dy) && !board[x][y + 2*dy].isOccupied())
                moves.add(new Position(x, y + 2*dy));
        }
        for (int dx : new int[]{-1, 1})
        {
            if (!isValidPosition(x + dx, y + dy)) continue;
            Position diag = new Position(x + dx, y + dy);
            BoardSquare sq = board[x + dx][y + dy];
            if (sq.isOccupied() && !sq.getCurrentPiece().isFriendly(piece)) moves.add(diag);
            else if (diag.equals(enPassantTarget)) moves.add(diag);
        }
        return moves;
    }

    private Set<Position> calculateCastlingMoves()
    {
        Set<Position> moves = new HashSet<>();
        if (!piece.isFirstMove()) return moves;
        int x = piece.getPosition().getX(), y = piece.getPosition().getY();
        if (x != 4) return moves;
        if (isInCheck(piece, enemyPieces)) return moves;

        Set<Position> attacked = getEnemyAttackedSquares();

        BoardSquare ksr = board[7][y];
        if (ksr.isOccupied())
        {
            ChessPiece kr = ksr.getCurrentPiece();
            if (kr.getType() == Piece.ROOK && kr.getColor().equals(piece.getColor()) &&
                kr.isFirstMove() && !board[5][y].isOccupied() && !board[6][y].isOccupied() &&
                !attacked.contains(new Position(5, y)) && !attacked.contains(new Position(6, y)))
                moves.add(new Position(6, y));
        }
        BoardSquare qsr = board[0][y];
        if (qsr.isOccupied())
        {
            ChessPiece qr = qsr.getCurrentPiece();
            if (qr.getType() == Piece.ROOK && qr.getColor().equals(piece.getColor()) &&
                qr.isFirstMove() && !board[1][y].isOccupied() && !board[2][y].isOccupied() &&
                !board[3][y].isOccupied() && !attacked.contains(new Position(3, y)) &&
                !attacked.contains(new Position(2, y)))
                moves.add(new Position(2, y));
        }
        return moves;
    }

    private Set<Position> getEnemyAttackedSquares()
    {
        Set<Position> attacked = new HashSet<>();
        Position kingPos = piece.getPosition();
        for (ChessPiece enemy : enemyPieces)
        {
            if (!enemy.isAlive()) continue;
            switch (enemy.getType())
            {
                case PAWN   -> attacked.addAll(getPawnAttackSquares(enemy));
                case KNIGHT, KING -> { if (enemy.getAllowedMoves() != null) attacked.addAll(enemy.getAllowedMoves()); }
                case ROOK   -> { for (int[] d : CARDINAL) attacked.addAll(slidingAttacksThrough(enemy, d[0], d[1], kingPos)); }
                case BISHOP -> { for (int[] d : DIAGONAL) attacked.addAll(slidingAttacksThrough(enemy, d[0], d[1], kingPos)); }
                case QUEEN  -> { for (int[] d : ALL_DIRS)  attacked.addAll(slidingAttacksThrough(enemy, d[0], d[1], kingPos)); }
            }
        }
        return attacked;
    }

    private Set<Position> slidingAttacksThrough(ChessPiece slider, int dx, int dy, Position kingPos)
    {
        Set<Position> attacks = new HashSet<>();
        int x = slider.getPosition().getX() + dx, y = slider.getPosition().getY() + dy;
        while (isValidPosition(x, y))
        {
            attacks.add(new Position(x, y));
            if (!new Position(x, y).equals(kingPos) && board[x][y].isOccupied()) break;
            x += dx; y += dy;
        }
        return attacks;
    }

    private static Set<Position> getPawnAttackSquares(ChessPiece pawn)
    {
        Set<Position> sq = new HashSet<>();
        int x = pawn.getPosition().getX(), y = pawn.getPosition().getY();
        int dy = pawn.getColor() == TeamColor.WHITE ? 1 : -1;
        if (isValidPosition(x-1, y+dy)) sq.add(new Position(x-1, y+dy));
        if (isValidPosition(x+1, y+dy)) sq.add(new Position(x+1, y+dy));
        return sq;
    }

    public static boolean isInCheck(ChessPiece king, ChessPiece[] enemies)
    {
        for (ChessPiece e : enemies)
            if (e.isAlive() && e.getAllowedMoves() != null && e.getAllowedMoves().contains(king.getPosition()))
                return true;
        return false;
    }

    public static List<ChessPiece> findAttackers(ChessPiece king, ChessPiece[] enemies)
    {
        List<ChessPiece> list = new ArrayList<>();
        for (ChessPiece e : enemies)
            if (e.isAlive() && e.getAllowedMoves() != null && e.getAllowedMoves().contains(king.getPosition()))
                list.add(e);
        return list;
    }

    public static Set<Position> getCheckResolvingPositions(Position kingPos, ChessPiece attacker)
    {
        Set<Position> res = new HashSet<>();
        res.add(attacker.getPosition());
        Piece t = attacker.getType();
        if (t == Piece.ROOK || t == Piece.BISHOP || t == Piece.QUEEN)
            res.addAll(getSquaresBetween(attacker.getPosition(), kingPos));
        return res;
    }

    private static Set<Position> getSquaresBetween(Position from, Position to)
    {
        Set<Position> sq = new HashSet<>();
        int dx = Integer.signum(to.getX()-from.getX()), dy = Integer.signum(to.getY()-from.getY());
        int x = from.getX()+dx, y = from.getY()+dy;
        while (x != to.getX() || y != to.getY()) { sq.add(new Position(x,y)); x+=dx; y+=dy; }
        return sq;
    }

    public static boolean isValidPosition(int x, int y) { return x >= 0 && x < 8 && y >= 0 && y < 8; }
    public static boolean isValidPosition(Position p)   { return isValidPosition(p.getX(), p.getY()); }
}
