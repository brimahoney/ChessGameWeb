import { useState } from 'react';
import Board from './components/Board';
import GameControls from './components/GameControls';
import { useChessSocket } from './hooks/useChessSocket';

export default function App() {
  const { gameState, playerColor, isHotseat, connected, error, createGame, makeMove } = useChessSocket();
  const [pieceSet, setPieceSet] = useState('Classic');

  return (
    <div className="app">
      <h1 className="title">Chess</h1>
      {error && <div className="error-banner">{error}</div>}
      <div className="main-layout">
        <div className="board-area">
          {gameState
            ? <Board gameState={gameState} playerColor={playerColor} isHotseat={isHotseat} pieceSet={pieceSet} onMove={makeMove} />
            : <div className="no-game">Press <strong>New Game</strong> to start</div>
          }
        </div>
        <GameControls
          gameState={gameState}
          playerColor={playerColor}
          connected={connected}
          onNewGame={createGame}
          pieceSet={pieceSet}
          onPieceSetChange={setPieceSet}
        />
      </div>
    </div>
  );
}
