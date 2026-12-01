package co.techo.commons.error;

import java.io.Serializable;

public record FieldError(String field, String message) implements Serializable {

    public FieldError {
        if (field == null || field.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("El campo y el mensaje son obligatorios");
        }
    }
}
