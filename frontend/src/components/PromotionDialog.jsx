// import { getPieceSymbol } from '../utils/pieceSymbols';

const CHOICES = ['QUEEN', 'ROOK', 'BISHOP', 'KNIGHT'];

function pieceImageSrc(pieceSet, type, color) {
  const c = color.charAt(0) + color.slice(1).toLowerCase();
  const t = type.charAt(0)  + type.slice(1).toLowerCase();
  return `/images/${pieceSet}/${c}_${t}.png`;
}

export default function PromotionDialog({ color, pieceSet, onSelect }) {
  return (
    <div className="promotion-overlay">
      <div className="promotion-dialog">
        <p>Choose promotion piece:</p>
        <div className="promotion-choices">
          {CHOICES.map(type => (
            <button key={type} className="promotion-btn" onClick={() => onSelect(type)}>
              <img
                className="piece"
                src={pieceImageSrc(pieceSet, type, color)}
                alt={type}
                draggable={false}
              />
              {/* <span className={`piece piece-${color.toLowerCase()}`}>
                {getPieceSymbol(type, color)}
              </span> */}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
