package it.thegame.websocket;

import it.thegame.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class WebSocketExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(WebSocketExceptionHandler.class);

    public ErrorResponse toResponse(Exception exception) {
        if (exception instanceof IllegalArgumentException
                || exception instanceof jakarta.validation.ConstraintViolationException) {
            String message = exception.getMessage();
            return new ErrorResponse(message == null || message.isBlank() ? "Richiesta non valida." : message);
        }

        if (exception instanceof com.fasterxml.jackson.core.JsonProcessingException) {
            return new ErrorResponse("Messaggio JSON non valido.");
        }

        log.error("Errore durante la gestione di un messaggio WebSocket", exception);
        return new ErrorResponse("Errore interno. Riprova.");
    }
}
