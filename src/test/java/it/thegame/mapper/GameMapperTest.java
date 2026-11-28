package it.thegame.mapper;

import it.thegame.dto.response.GameStateResponse;
import it.thegame.model.Player;
import it.thegame.model.Room;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameMapperTest {
    @Test
    void responseContainsOnlyRecipientHandAndPublicOpponentCounts() {
        Room room = new Room("1234");
        Player first = room.addPlayer("Uno", "s1");
        Player second = room.addPlayer("Due", "s2");
        room.start();

        GameStateResponse response = new GameMapper().toGameState(room, first);

        assertEquals(first.id(), response.you());
        assertEquals(first.hand(), response.hand());
        assertEquals(2, response.players().size());
        assertTrue(response.players().get(0).isYou());
        assertFalse(response.players().get(1).isYou());
        assertEquals(second.hand().size(), response.players().get(1).handCount());
        assertNotNull(response.tops());
    }
}
