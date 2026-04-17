import { useState } from 'react';
import Square from './Square';
import PromotionDialog from './PromotionDialog';

export default function Board({ gameState, playerColor, isHotseat, pieceSet, onMove }) {
  const [selected,       setSelected]       = useState(null);   // { file, rank }
  const [legalTargets,   setLegalTargets]   = useState(new Set());
  const [pendingPromo,   setPendingPromo]   = useState(null);   // { fromFile, fromRank, toFile, toRank }
  // const [lastMove, setLastMove] = useState(null);  // replaced by gameState.lastMove from server

  // Derive last move from server state so AI moves are also highlighted
  const lm = gameState?.lastMove;
  const lastMove = lm ? { fromFile: lm[0], fromRank: lm[1], toFile: lm[2], toRank: lm[3] } : null;

  const isFlipped = playerColor === 'BLACK';
  const isGameOver = gameState?.status === 'CHECKMATE'
                  || gameState?.status === 'STALEMATE'
                  || gameState?.status === 'DRAW';

  function handleSquareClick(file, rank) {
    if (!gameState || isGameOver) return;
    if (!isHotseat && gameState.turn !== playerColor) return;   // wait for your turn (not applicable in hotseat)

    const key = `${file},${rank}`;
    const piece = gameState.board[file]?.[rank];

    // In hotseat, only the current turn's pieces are selectable
    const activeColor = isHotseat ? gameState.turn : playerColor;

    if (selected) {
      const selKey = `${selected.file},${selected.rank}`;
      const targets = gameState.allowedMoves?.[selKey] ?? [];

      if (targets.includes(key)) {
        // Legal move — check for pawn promotion
        const movingPiece = gameState.board[selected.file]?.[selected.rank];
        const isPromo = movingPiece?.type === 'PAWN' &&
          ((movingPiece.color === 'WHITE' && rank === 7) ||
           (movingPiece.color === 'BLACK' && rank === 0));

        if (isPromo) {
          setPendingPromo({ fromFile: selected.file, fromRank: selected.rank, toFile: file, toRank: rank });
        } else {
          onMove(selected.file, selected.rank, file, rank, null);
        }
        setSelected(null);
        setLegalTargets(new Set());
      } else if (piece?.color === activeColor) {
        // Select a different own piece
        setSelected({ file, rank });
        setLegalTargets(new Set(gameState.allowedMoves?.[key] ?? []));
      } else {
        setSelected(null);
        setLegalTargets(new Set());
      }
    } else {
      if (piece?.color === activeColor) {
        setSelected({ file, rank });
        setLegalTargets(new Set(gameState.allowedMoves?.[key] ?? []));
      }
    }
  }

  function handlePromotion(pieceType) {
    if (!pendingPromo) return;
    onMove(pendingPromo.fromFile, pendingPromo.fromRank,
           pendingPromo.toFile,   pendingPromo.toRank, pieceType);
    setPendingPromo(null);
  }

  const squares = [];
  for (let displayRow = 0; displayRow < 8; displayRow++) {
    const rank = isFlipped ? displayRow : 7 - displayRow;
    for (let displayCol = 0; displayCol < 8; displayCol++) {
      const file  = isFlipped ? 7 - displayCol : displayCol;
      const piece = gameState?.board[file]?.[rank] ?? null;
      const isLight   = (file + rank) % 2 !== 0;
      const key       = `${file},${rank}`;
      const isSel     = selected?.file === file && selected?.rank === rank;
      const isTgt     = legalTargets.has(key);
      const isLast    = lastMove && (
        (lastMove.fromFile === file && lastMove.fromRank === rank) ||
        (lastMove.toFile   === file && lastMove.toRank   === rank));

      squares.push(
        <Square
          key={key}
          file={file} rank={rank}
          piece={piece}
          pieceSet={pieceSet}
          isLight={isLight}
          isSelected={isSel}
          isTarget={isTgt}
          isLastMove={isLast}
          onClick={() => handleSquareClick(file, rank)}
        />
      );
    }
  }

  // Rank and file labels
  const rankLabels = [];
  const fileLabels = [];
  for (let i = 0; i < 8; i++) {
    const rank = isFlipped ? i + 1 : 8 - i;
    rankLabels.push(<div key={i} className="rank-label">{rank}</div>);
  }
  for (let i = 0; i < 8; i++) {
    const file = isFlipped ? 7 - i : i;
    fileLabels.push(<div key={i} className="file-label">{String.fromCharCode(97 + file)}</div>);
  }

  return (
    <div className="board-wrapper">
      <div className="rank-labels">{rankLabels}</div>
      <div>
        <div className="board-grid">{squares}</div>
        <div className="file-labels">{fileLabels}</div>
      </div>
      {pendingPromo && (
        <PromotionDialog color={playerColor} pieceSet={pieceSet} onSelect={handlePromotion} />
      )}
    </div>
  );
}
