package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainExceptionTest {

    private static final class TooManyRequests extends DomainException {

        private static final long serialVersionUID = 1L;

        private TooManyRequests(String code, String detail, List<FieldError> errors) {
            super(429, "Demasiadas solicitudes", code, detail, errors);
        }
    }

    @Test
    void turnsIntoProblemDetails() {
        List<FieldError> errors = List.of(new FieldError("amount", "x"));
        DomainException exception = new TooManyRequests("SLOW_DOWN", "Espera un momento.", errors);

        ProblemDetails problem = exception.toProblemDetails(URI.create("/payments"), "req-1");

        assertEquals(
                new ProblemDetails(ProblemDetails.BLANK_TYPE, "Demasiadas solicitudes", 429, "Espera un momento.",
                        URI.create("/payments"), "SLOW_DOWN", "req-1", errors),
                problem);
        assertEquals("Espera un momento.", exception.getMessage());
        assertEquals("Demasiadas solicitudes", exception.title());
    }

    @Test
    void acceptsAProblemWithoutInstance() {
        DomainException exception = new TooManyRequests("SLOW_DOWN", "Espera.", List.of());

        assertNull(exception.toProblemDetails(null, "req-1").instance());
    }

    @Test
    void keepsItsErrorsWhenSerialized() throws IOException, ClassNotFoundException {
        List<FieldError> errors = List.of(new FieldError("amount", "x"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(new ConflictException("Ya existe."));
            output.writeObject(new ValidationException(errors));
        }

        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertEquals(409, ((ConflictException) input.readObject()).status());
            assertEquals(errors, ((ValidationException) input.readObject()).errors());
        }
    }

    @Test
    void requiresCodeAndDetail() {
        assertThrows(NullPointerException.class, () -> new TooManyRequests(null, "d", List.of()));
        assertThrows(NullPointerException.class, () -> new TooManyRequests("C", null, List.of()));
        assertThrows(NullPointerException.class, () -> new TooManyRequests("C", "d", null));
    }
}
