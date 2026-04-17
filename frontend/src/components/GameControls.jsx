import { useState } from 'react';

const STATUS_COLOR = {
  CHECKMATE: '#e8c060',
  STALEMATE: '#e8c060',
  DRAW:      '#e8c060',
  CHECK:     '#ff8080',
  ACTIVE:    '#a0c0d0',
};

const PIECE_SETS = ['Classic', 'Frogs'];

export default function GameControls({ gameState, playerColor, connected, onNewGame, pieceSet, onPieceSetChange }) {
  const [difficulty,  setDifficulty]  = useState('HUMAN');
  const [colorChoice, setColorChoice] = useState('WHITE');

  const status = gameState?.status ?? '';
  const message = gameState?.message ?? '';
  const moves = gameState?.moveHistory ?? [];

  return (
    <div className="controls">
      <div className="controls-top">
        <div className="new-game-form">
          <label>
            vs:&nbsp;
            <select value={difficulty} onChange={e => setDifficulty(e.target.value)}>
              <option value="HUMAN">Human</option>
              <option value="EASY">Easy AI</option>
              <option value="HARD">Hard AI</option>
              <option value="EXPERT">Expert AI</option>
            </select>
          </label>
          <label>
            Play as:&nbsp;
            <select value={colorChoice} onChange={e => setColorChoice(e.target.value)}>
              <option value="WHITE">White</option>
              <option value="BLACK">Black</option>
            </select>
          </label>
          <label>
            Pieces:&nbsp;
            <select value={pieceSet} onChange={e => onPieceSetChange(e.target.value)}>
              {PIECE_SETS.map(s => <option key={s} value={s}>{s}</option>)}
            </select>
          </label>
          <button className="new-game-btn" onClick={() => onNewGame(difficulty, colorChoice)}>
            New Game
          </button>
        </div>

        {gameState && (
          <div className="status-area">
            <span className="turn-indicator" style={{ color: gameState.turn === 'WHITE' ? '#fff' : '#888' }}>
              ● {gameState.turn === 'WHITE' ? 'White' : 'Black'}&apos;s turn
            </span>
            {message && (
              <span className="status-msg" style={{ color: STATUS_COLOR[status] ?? '#fff' }}>
                {message}
              </span>
            )}
          </div>
        )}
      </div>

      {moves.length > 0 && (
        <div className="move-history">
          {moves.reduce((rows, move, i) => {
            if (i % 2 === 0) rows.push([i / 2 + 1, move]);
            else rows[rows.length - 1].push(move);
            return rows;
          }, []).map(row => (
            <div key={row[0]} className="move-row">
              <span className="move-num">{row[0]}.</span>
              <span className="move">{row[1]}</span>
              {row[2] && <span className="move">{row[2]}</span>}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
