// import { getPieceSymbol } from '../utils/pieceSymbols';

function pieceImageSrc(pieceSet, type, color) {
  const c = color.charAt(0) + color.slice(1).toLowerCase(); // WHITE -> White
  const t = type.charAt(0)  + type.slice(1).toLowerCase();  // KING  -> King
  return `/images/${pieceSet}/${c}_${t}.png`;
}

export default function Square({ file, rank, piece, pieceSet, isLight, isSelected, isTarget, isLastMove, onClick }) {
  let bg = isLight ? '#f0d9b5' : '#b58863';
  if (isSelected)  bg = '#f6f669';
  if (isLastMove && !isSelected) bg = isLight ? '#cdd16e' : '#aaa23a';

  return (
    <div
      className="square"
      style={{ background: bg, cursor: piece || isTarget ? 'pointer' : 'default' }}
      onClick={onClick}
    >
      {isTarget && <div className="move-dot" />}
      {piece && (
        <>
          <img
            className="piece"
            src={pieceImageSrc(pieceSet, piece.type, piece.color)}
            alt={`${piece.color} ${piece.type}`}
            draggable={false}
          />
          {/* <span className={`piece piece-${piece.color.toLowerCase()}`}>
            {getPieceSymbol(piece.type, piece.color)}
          </span> */}
        </>
      )}
    </div>
  );
}
