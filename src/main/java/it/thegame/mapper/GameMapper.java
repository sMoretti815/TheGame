package it.thegame.mapper;

import it.thegame.dto.response.ChatMessageResponse;
import it.thegame.dto.response.GameStateResponse;
import it.thegame.dto.response.PlayerResponse;
import it.thegame.model.Player;
import it.thegame.model.Room;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Arrays;

@Component
public class GameMapper {
    public GameStateResponse toGameState(Room room, Player recipient) {
        List<PlayerResponse> players = room.players().stream()
                .map(player -> toPlayerResponse(player, recipient))
                .toList();

        Player current = room.currentPlayer();
        List<ChatMessageResponse> chat = room.chatMessages().stream()
                .map(message -> new ChatMessageResponse(message.player(), message.text()))
                .toList();

        return new GameStateResponse(
                "state",
                room.code(),
                recipient.id(),
                players,
                room.isStarted(),
                room.isFinished(),
                current == null ? "" : current.id(),
                current == null ? "" : current.name(),
                Arrays.stream(room.tops()).boxed().toList(),
                room.deckCount(),
                List.copyOf(recipient.hand()),
                room.playedThisTurn(),
                chat,
                room.isHost(recipient),
                room.isFinished() ? room.score() : null
        );
    }

    private PlayerResponse toPlayerResponse(Player player, Player recipient) {
        return new PlayerResponse(
                player.id(),
                player.name(),
                player.hand().size(),
                player.id().equals(recipient.id())
        );
    }
}
