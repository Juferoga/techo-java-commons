package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class NotFoundExceptionTest {

    @Test
    void turnsIntoA404Problem() {
        ProblemDetails problem = new NotFoundException("No encontramos el contrato.").toProblemDetails(null, "req-1");

        assertEquals(404, problem.status());
        assertEquals("No encontrado", problem.title());
        assertEquals("NOT_FOUND", problem.code());
        assertEquals("No encontramos el contrato.", problem.detail());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void acceptsASpecificCode() {
        NotFoundException exception = new NotFoundException("LEASE_NOT_FOUND", "No encontramos el contrato.");

        assertEquals("LEASE_NOT_FOUND", exception.code());
        assertEquals("No encontramos el contrato.", exception.detail());
        assertEquals(404, exception.status());
    }
}
