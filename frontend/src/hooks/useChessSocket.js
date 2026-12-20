import { useState, useRef, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
// import SockJS from 'sockjs-client';  // replaced with native WebSocket — SockJS caused ECONNRESET with Vite proxy

export function useChessSocket() {
  const [gameState,   setGameState]   = useState(null);
  const [playerColor, setPlayerColor] = useState('WHITE');
  const [playerToken, setPlayerToken] = useState(null);
  const [gameId,      setGameId]      = useState(null);
  const [connected,   setConnected]   = useState(false);
  const [isHotseat,   setIsHotseat]   = useState(false);
  const [error,       setError]       = useState(null);
  const clientRef = useRef(null);

  const connectSocket = useCallback((gId) => {
    if (clientRef.current) clientRef.current.deactivate();

    // const wsUrl = `ws://${window.location.host}/ws`;  // broke on https (e.g. Codespaces): browsers block ws:// from an https page
    const wsProtocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const wsUrl = `${wsProtocol}://${window.location.host}/ws`;
    const client = new Client({
      brokerURL: wsUrl,
      // webSocketFactory: () => new SockJS('/ws'),  // was SockJS
      reconnectDelay: 5000,
      onConnect: () => {
        setConnected(true);
        client.subscribe(`/topic/game/${gId}`, (msg) => {
          setGameState(JSON.parse(msg.body));
        });
        // Fetch current state in case AI already moved before WS subscription was ready
        fetch(`/api/games/${gId}/state`)
          .then(r => r.json())
          .then(state => setGameState(state))
          .catch(() => {});
      },
      onDisconnect: () => setConnected(false),
      onStompError: (frame) => setError('WebSocket error: ' + frame.headers?.message),
    });

    client.activate();
    clientRef.current = client;
  }, []);

  const createGame = useCallback(async (difficulty, color) => {
    setError(null);
    try {
      const res = await fetch('/api/games', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ difficulty, playerColor: color }),
      });
      if (!res.ok) throw new Error('Failed to create game');
      const data = await res.json();
      setGameId(data.gameId);
      setPlayerColor(data.playerColor);
      setPlayerToken(data.playerToken);
      setGameState(data.initialState);
      setIsHotseat(difficulty === 'HUMAN');
      connectSocket(data.gameId);
    } catch (e) {
      setError(e.message);
    }
  }, [connectSocket]);

  const makeMove = useCallback((fromFile, fromRank, toFile, toRank, promotion = null) => {
    if (!clientRef.current || !connected || !gameId) return;
    clientRef.current.publish({
      destination: '/app/game.move',
      body: JSON.stringify({ gameId, playerToken, fromFile, fromRank, toFile, toRank, promotion }),
    });
  }, [connected, gameId, playerToken]);

  return { gameState, playerColor, isHotseat, connected, error, createGame, makeMove };
}
