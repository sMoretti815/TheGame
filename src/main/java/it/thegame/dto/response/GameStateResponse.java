package it.thegame.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GameStateResponse(
        String type,
        String code,
        String you,
        List<PlayerResponse> players,
        boolean started,
        boolean finished,
        String turn,
        String turnName,
        List<Integer> tops,
        int deckCount,
        List<Integer> hand,
        int playedThisTurn,
        List<ChatMessageResponse> chat,
        boolean isHost,
        Integer score
) {}
