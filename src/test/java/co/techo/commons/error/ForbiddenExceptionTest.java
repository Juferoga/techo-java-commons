package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ForbiddenExceptionTest {

    @Test
    void turnsIntoA403Problem() {
        ProblemDetails problem = new ForbiddenException("No tienes permiso.").toProblemDetails(null, "req-1");

        assertEquals(403, problem.status());
        assertEquals("Prohibido", problem.title());
        assertEquals("FORBIDDEN", problem.code());
        assertEquals("No tienes permiso.", problem.detail());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void acceptsASpecificCode() {
        ForbiddenException exception = new ForbiddenException("ADMIN_ONLY", "No tienes permiso.");

        assertEquals("ADMIN_ONLY", exception.code());
        assertEquals("No tienes permiso.", exception.detail());
        assertEquals(403, exception.status());
    }
}
