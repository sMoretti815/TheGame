package it.thegame.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.thegame.model.Player;
import it.thegame.model.Room;
import it.thegame.service.GameService;
import it.thegame.service.RoomService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Locale;
import java.util.Map;

@Component
public class GameSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper json;
    private final RoomService roomService;
    private final GameService gameService;

    public GameSocketHandler(ObjectMapper json, RoomService roomService, GameService gameService) {
        this.json = json;
        this.roomService = roomService;
        this.gameService = gameService;
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        roomService.disconnect(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            JsonNode request = json.readTree(message.getPayload());
            String action = request.path("action").asText("");
            switch (action) {
                case "create" -> {
                    PlayerConnection connection = roomService.createRoom(
                            request.path("name").asText("Giocatore"), session
                    );
                    sendState(connection);
                }
                case "join" -> {
                    PlayerConnection connection = roomService.joinRoom(
                            request.path("code").asText("").toUpperCase(Locale.ROOT),
                            request.path("name").asText("Giocatore"),
                            session
                    );
                    synchronized (connection.room()) {
                        broadcast(connection.room());
                    }
                }
                case "start" -> withRoom(session, (room, player) -> {
                    gameService.start(room, player);
                    broadcast(room);
                });
                case "play" -> withRoom(session, (room, player) -> {
                    gameService.play(
                            room, player,
                            request.path("value").asInt(-1),
                            request.path("pile").asInt(-1)
                    );
                    broadcast(room);
                });
                case "endTurn" -> withRoom(session, (room, player) -> {
                    gameService.endTurn(room, player);
                    broadcast(room);
                });
                case "chat" -> withRoom(session, (room, player) -> {
                    if (gameService.chat(room, player, request.path("text").asText(""))) {
                        broadcast(room);
                    }
                });
                case "state" -> sendCurrentState(session);
                default -> send(session, Map.of(
                        "type", "error",
                        "message", "Azione non riconosciuta."
                ));
            }
        } catch (Exception exception) {
            send(session, Map.of("type", "error", "message", safe(exception.getMessage())));
        }
    }

    private void withRoom(WebSocketSession session, RoomAction action) throws Exception {
        PlayerConnection connection = roomService.connectionFor(session);
        if (connection == null) {
            throw new IllegalArgumentException("Crea o raggiungi una stanza prima.");
        }
        synchronized (connection.room()) {
            action.run(connection.room(), connection.player());
        }
    }

    private void sendCurrentState(WebSocketSession session) throws Exception {
        PlayerConnection connection = roomService.connectionFor(session);
        if (connection != null) sendState(connection);
    }

    private void sendState(PlayerConnection connection) throws Exception {
        synchronized (connection.room()) {
            send(connection.session(), connection.room().stateFor(connection.player()));
        }
    }

    private void broadcast(Room room) throws Exception {
        for (Player player : room.players()) {
            PlayerConnection connection = roomService.connectionForSessionId(player.sessionId());
            if (connection != null) {
                send(connection.session(), room.stateFor(player));
            }
        }
    }

    private void send(WebSocketSession session, Object payload) throws Exception {
        if (session != null && session.isOpen()) {
            synchronized (session) {
                session.sendMessage(new TextMessage(json.writeValueAsString(payload)));
            }
        }
    }

    private String safe(String message) {
        return message == null ? "Errore" : message;
    }

    @FunctionalInterface
    private interface RoomAction {
        void run(Room room, Player player) throws Exception;
    }
}
