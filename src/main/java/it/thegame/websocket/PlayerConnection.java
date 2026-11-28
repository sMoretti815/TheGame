package it.thegame.websocket;

import it.thegame.model.Player;
import it.thegame.model.Room;
import org.springframework.web.socket.WebSocketSession;

public record PlayerConnection(Room room, Player player, WebSocketSession session) {
}
