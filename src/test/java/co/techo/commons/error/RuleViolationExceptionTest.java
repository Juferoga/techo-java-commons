package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RuleViolationExceptionTest {

    @Test
    void turnsIntoA422Problem() {
        ProblemDetails problem = new RuleViolationException("La llave ya se usó con otro contenido.").toProblemDetails(null, "req-1");

        assertEquals(422, problem.status());
        assertEquals("Contenido no procesable", problem.title());
        assertEquals("RULE_VIOLATION", problem.code());
        assertEquals("La llave ya se usó con otro contenido.", problem.detail());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void acceptsASpecificCode() {
        RuleViolationException exception = new RuleViolationException("IDEMPOTENCY_KEY_REUSED", "La llave ya se usó con otro contenido.");

        assertEquals("IDEMPOTENCY_KEY_REUSED", exception.code());
        assertEquals("La llave ya se usó con otro contenido.", exception.detail());
        assertEquals(422, exception.status());
    }
}
