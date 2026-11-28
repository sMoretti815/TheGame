package it.thegame.dto.response;

public record PlayerResponse(
        String id,
        String name,
        int handCount,
        boolean isYou
) {}
