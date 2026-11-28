package it.thegame.dto.response;

public record ErrorResponse(String type, String message) {
    public ErrorResponse(String message) {
        this("error", message);
    }
}
