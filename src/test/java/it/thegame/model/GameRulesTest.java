package it.thegame.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameRulesTest {
    @Test
    void ascendingPilesAcceptHigherValuesOrReverseStepOfTen() {
        assertTrue(Room.isLegalMove(42, 0, 30));
        assertTrue(Room.isLegalMove(20, 1, 30));
        assertFalse(Room.isLegalMove(29, 0, 30));
    }

    @Test
    void descendingPilesAcceptLowerValuesOrReverseStepOfTen() {
        assertTrue(Room.isLegalMove(42, 2, 50));
        assertTrue(Room.isLegalMove(60, 3, 50));
        assertFalse(Room.isLegalMove(51, 2, 50));
    }

    @Test
    void invalidPileIsNeverLegal() {
        assertFalse(Room.isLegalMove(10, -1, 1));
        assertFalse(Room.isLegalMove(10, 4, 1));
    }
}
