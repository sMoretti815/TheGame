package it.thegame.service;

import it.thegame.model.Player;
import it.thegame.model.Room;
import it.thegame.websocket.PlayerConnection;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RoomService {
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, PlayerConnection> connections = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public PlayerConnection createRoom(String name, WebSocketSession session) {
        while (true) {
            String code = String.format("%04d", random.nextInt(10_000));
            Room room = new Room(code);
            Player player = room.addPlayer(name, session.getId());
            if (rooms.putIfAbsent(code, room) == null) {
                PlayerConnection connection = new PlayerConnection(room, player, session);
                connections.put(session.getId(), connection);
                return connection;
            }
        }
    }

    public PlayerConnection joinRoom(String code, String name, WebSocketSession session) {
        Room room = rooms.get(code);
        if (room == null) throw new IllegalArgumentException("Stanza non trovata.");

        synchronized (room) {
            Player player = room.addPlayer(name, session.getId());
            PlayerConnection connection = new PlayerConnection(room, player, session);
            connections.put(session.getId(), connection);
            return connection;
        }
    }

    public PlayerConnection connectionFor(WebSocketSession session) {
        return connections.get(session.getId());
    }

    public PlayerConnection connectionForSessionId(String sessionId) {
        return connections.get(sessionId);
    }

    public void disconnect(WebSocketSession session) {
        connections.remove(session.getId());
    }
}
