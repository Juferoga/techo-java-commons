package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ConflictExceptionTest {

    @Test
    void turnsIntoA409Problem() {
        ProblemDetails problem = new ConflictException("La unidad ya está arrendada.").toProblemDetails(null, "req-1");

        assertEquals(409, problem.status());
        assertEquals("Conflicto", problem.title());
        assertEquals("CONFLICT", problem.code());
        assertEquals("La unidad ya está arrendada.", problem.detail());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void acceptsASpecificCode() {
        ConflictException exception = new ConflictException("UNIT_ALREADY_LEASED", "La unidad ya está arrendada.");

        assertEquals("UNIT_ALREADY_LEASED", exception.code());
        assertEquals("La unidad ya está arrendada.", exception.detail());
        assertEquals(409, exception.status());
    }
}
