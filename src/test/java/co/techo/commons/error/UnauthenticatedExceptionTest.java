package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class UnauthenticatedExceptionTest {

    @Test
    void turnsIntoA401Problem() {
        ProblemDetails problem = new UnauthenticatedException("Inicia sesión para continuar.").toProblemDetails(null, "req-1");

        assertEquals(401, problem.status());
        assertEquals("No autorizado", problem.title());
        assertEquals("UNAUTHENTICATED", problem.code());
        assertEquals("Inicia sesión para continuar.", problem.detail());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void acceptsASpecificCode() {
        UnauthenticatedException exception = new UnauthenticatedException("SESSION_EXPIRED", "Inicia sesión para continuar.");

        assertEquals("SESSION_EXPIRED", exception.code());
        assertEquals("Inicia sesión para continuar.", exception.detail());
        assertEquals(401, exception.status());
    }
}
