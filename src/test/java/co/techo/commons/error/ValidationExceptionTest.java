package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValidationExceptionTest {

    private static final List<FieldError> ERRORS = List.of(new FieldError("page", "Debe ser desde 0."));

    @Test
    void isABadRequestWithDefaultTexts() {
        ProblemDetails problem = new ValidationException(ERRORS).toProblemDetails(null, "req-1");

        assertEquals(400, problem.status());
        assertEquals("Solicitud incorrecta", problem.title());
        assertEquals("VALIDATION_ERROR", problem.code());
        assertEquals("La solicitud tiene datos no válidos.", problem.detail());
        assertEquals(ERRORS, problem.errors());
    }

    @Test
    void acceptsASpecificDetailAndCode() {
        ValidationException withDetail = new ValidationException("Falta el cuerpo.", List.of());
        ValidationException withCode = new ValidationException("MISSING_IDEMPOTENCY_KEY", "Falta la llave.", ERRORS);

        assertEquals("VALIDATION_ERROR", withDetail.code());
        assertEquals("Falta el cuerpo.", withDetail.detail());
        assertEquals("MISSING_IDEMPOTENCY_KEY", withCode.code());
        assertEquals("Falta la llave.", withCode.detail());
    }

    @Test
    void doesNotShareItsErrors() {
        List<FieldError> source = new ArrayList<>(ERRORS);
        ValidationException exception = new ValidationException(source);

        source.clear();

        assertEquals(ERRORS, exception.errors());
        assertThrows(UnsupportedOperationException.class, () -> exception.errors().clear());
    }
}
