package chessgame.model;

import java.util.Set;

public class ChessPiece
{
    private Position position;
    private final TeamColor color;
    private Piece type;
    private boolean isFirstMove = true;
    private boolean isAlive = true;
    private Set<Position> allowedMoves;

    public ChessPiece(Position position, TeamColor color, Piece type)
    {
        this.position = position;
        this.color    = color;
        this.type     = type;
    }

    public Position  getPosition()  { return position; }
    public TeamColor getColor()     { return color; }
    public Piece     getType()      { return type; }
    public String    getName()      { return type.getName(); }
    public double    getStrength()  { return type.getStrength(); }
    public boolean   isFirstMove()  { return isFirstMove; }
    public boolean   isAlive()      { return isAlive; }

    public void setPosition(Position p)        { this.position = p; }
    public void setMoved()                     { isFirstMove = false; }
    public void setIsAlive(boolean alive)      { this.isAlive = alive; }
    public void promote(Piece newType)         { this.type = newType; }

    public Set<Position> getAllowedMoves()                  { return allowedMoves; }
    public void          setAllowedMoves(Set<Position> m)  { this.allowedMoves = m; }

    public boolean isAllowedMove(Position p)
    {
        return allowedMoves != null && allowedMoves.contains(p);
    }

    public boolean isFriendly(ChessPiece other)
    {
        return other.getColor().equals(this.color);
    }
}
