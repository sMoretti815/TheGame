package it.thegame.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    @Test
    void twoPlayersReceiveSevenCardsEach() {
        Room room = new Room("1234");
        Player first = room.addPlayer("Uno", "s1");
        Player second = room.addPlayer("Due", "s2");

        room.start();

        assertEquals(7, first.hand().size());
        assertEquals(7, second.hand().size());
        assertEquals(84, room.deckCount());
        assertTrue((Boolean) room.stateFor(first).get("started"));
    }

    @Test
    void threePlayersReceiveSixCardsEach() {
        Room room = new Room("1234");
        Player first = room.addPlayer("Uno", "s1");
        Player second = room.addPlayer("Due", "s2");
        Player third = room.addPlayer("Tre", "s3");

        room.start();

        assertEquals(6, first.hand().size());
        assertEquals(6, second.hand().size());
        assertEquals(6, third.hand().size());
        assertEquals(80, room.deckCount());
    }

    @Test
    void stateExposesOnlyRecipientHand() {
        Room room = new Room("1234");
        Player first = room.addPlayer("Uno", "s1");
        room.addPlayer("Due", "s2");
        room.start();

        Map<String, Object> state = room.stateFor(first);
        assertEquals(first.hand(), state.get("hand"));
        List<?> players = (List<?>) state.get("players");
        assertEquals(2, players.size());
        assertFalse(((Map<?, ?>) players.get(1)).containsKey("hand"));
    }

    @Test
    void rejectsStartingWithOnlyOnePlayer() {
        Room room = new Room("1234");
        room.addPlayer("Solo", "s1");
        assertThrows(IllegalArgumentException.class, room::start);
    }
}
