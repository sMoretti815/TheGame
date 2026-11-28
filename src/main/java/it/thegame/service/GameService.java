package it.thegame.service;

import it.thegame.model.Player;
import it.thegame.model.Room;
import org.springframework.stereotype.Service;

@Service
public class GameService {
    public void start(Room room, Player player) {
        if (!room.isHost(player)) {
            throw new IllegalArgumentException("Solo chi ha creato la stanza può avviare.");
        }
        room.start();
    }

    public void play(Room room, Player player, int value, int pile) {
        room.play(player.id(), value, pile);
    }

    public void endTurn(Room room, Player player) {
        room.endTurn(player.id());
    }

    public boolean chat(Room room, Player player, String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty() || text.length() > 180) return false;
        if (text.matches(".*\\b([0-9]{1,3})\\b.*")) {
            throw new IllegalArgumentException(
                    "La chat non consente di scrivere numeri: comunicate senza rivelare le carte."
            );
        }
        room.addChatMessage(player.name(), text);
        return true;
    }
}
