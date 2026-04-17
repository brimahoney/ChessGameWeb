// Unicode chess piece symbols
const SYMBOLS = {
  WHITE: { KING: '♔', QUEEN: '♕', ROOK: '♖', BISHOP: '♗', KNIGHT: '♘', PAWN: '♙' },
  BLACK: { KING: '♚', QUEEN: '♛', ROOK: '♜', BISHOP: '♝', KNIGHT: '♞', PAWN: '♟' },
};

export function getPieceSymbol(type, color) {
  return SYMBOLS[color]?.[type] ?? '';
}
