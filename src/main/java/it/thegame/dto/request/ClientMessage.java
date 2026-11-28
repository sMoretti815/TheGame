package it.thegame.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClientMessage(
        @NotBlank(message = "Azione mancante.") String action,
        String name,
        @Pattern(regexp = "[0-9]{4}", message = "Codice stanza non valido.") String code,
        Integer value,
        Integer pile,
        @Size(max = 180, message = "Il messaggio può contenere al massimo 180 caratteri.") String text
) {
    public String safeName() {
        return name == null || name.isBlank() ? "Giocatore" : name;
    }
}
