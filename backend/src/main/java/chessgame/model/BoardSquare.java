package chessgame.model;

public class BoardSquare
{
    private final Position position;
    private final TeamColor color;
    private boolean isOccupied = false;
    private ChessPiece currentPiece;

    public BoardSquare(TeamColor color, Position position)
    {
        this.color    = color;
        this.position = position;
    }

    public Position  getPosition()     { return position; }
    public TeamColor getColor()        { return color; }
    public boolean   isOccupied()      { return isOccupied; }
    public ChessPiece getCurrentPiece() { return currentPiece; }

    public void setCurrentPiece(ChessPiece piece)
    {
        if (piece != null)
        {
            if (currentPiece != null) currentPiece.setIsAlive(false);
            piece.setPosition(this.position);
            this.currentPiece = piece;
            isOccupied = true;
        }
        else
        {
            this.currentPiece = null;
            isOccupied = false;
        }
    }

    /** Sets the piece reference directly with no side effects — for move simulation only. */
    public void setCurrentPieceDirect(ChessPiece piece)
    {
        this.currentPiece = piece;
        this.isOccupied   = (piece != null);
    }

    public void clearSquare() { setCurrentPiece(null); }
}
