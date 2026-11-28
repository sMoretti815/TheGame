package it.thegame.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.thegame.dto.request.ClientMessage;
import it.thegame.dto.response.ErrorResponse;
import it.thegame.mapper.GameMapper;
import it.thegame.model.Player;
import it.thegame.model.Room;
import it.thegame.service.GameService;
import it.thegame.service.RoomService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class GameSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper json;
    private final RoomService roomService;
    private final GameService gameService;
    private final GameMapper gameMapper;
    private final WebSocketExceptionHandler exceptionHandler;
    private final Validator validator;

    public GameSocketHandler(
            ObjectMapper json,
            RoomService roomService,
            GameService gameService,
            GameMapper gameMapper,
            WebSocketExceptionHandler exceptionHandler,
            Validator validator
    ) {
        this.json = json;
        this.roomService = roomService;
        this.gameService = gameService;
        this.gameMapper = gameMapper;
        this.exceptionHandler = exceptionHandler;
        this.validator = validator;
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        roomService.disconnect(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            ClientMessage request = json.readValue(message.getPayload(), ClientMessage.class);
            validate(request);

            switch (request.action()) {
                case "create" -> sendState(roomService.createRoom(request.safeName(), session));
                case "join" -> {
                    PlayerConnection connection = roomService.joinRoom(
                            request.code().toUpperCase(Locale.ROOT), request.safeName(), session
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
                    gameService.play(room, player,
                            request.value() == null ? -1 : request.value(),
                            request.pile() == null ? -1 : request.pile());
                    broadcast(room);
                });
                case "endTurn" -> withRoom(session, (room, player) -> {
                    gameService.endTurn(room, player);
                    broadcast(room);
                });
                case "chat" -> withRoom(session, (room, player) -> {
                    if (gameService.chat(room, player, request.text())) broadcast(room);
                });
                case "state" -> sendCurrentState(session);
                default -> send(session, new ErrorResponse("Azione non riconosciuta."));
            }
        } catch (Exception exception) {
            send(session, exceptionHandler.toResponse(exception));
        }
    }

    private void validate(ClientMessage request) {
        Set<ConstraintViolation<ClientMessage>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(" "));
            throw new IllegalArgumentException(message);
        }
        if ("join".equals(request.action()) && request.code() == null) {
            throw new IllegalArgumentException("Codice stanza obbligatorio.");
        }
        if ("play".equals(request.action()) && (request.value() == null || request.pile() == null)) {
            throw new IllegalArgumentException("Carta e pila sono obbligatorie.");
        }
    }

    private void withRoom(WebSocketSession session, RoomAction action) throws Exception {
        PlayerConnection connection = roomService.connectionFor(session);
        if (connection == null) throw new IllegalArgumentException("Crea o raggiungi una stanza prima.");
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
            send(connection.session(), gameMapper.toGameState(connection.room(), connection.player()));
        }
    }

    private void broadcast(Room room) throws Exception {
        for (Player player : room.players()) {
            PlayerConnection connection = roomService.connectionForSessionId(player.sessionId());
            if (connection != null) {
                send(connection.session(), gameMapper.toGameState(room, player));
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

    @FunctionalInterface
    private interface RoomAction {
        void run(Room room, Player player) throws Exception;
    }
}
