package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProblemDetailsTest {

    private static final URI INSTANCE = URI.create("/leases/42");
    private static final Set<String> STANDARD_MEMBERS = Set.of("type", "title", "status", "detail", "instance");

    @Test
    void usesTheMediaTypeOfRfc9457() {
        assertEquals("application/problem+json", ProblemDetails.MEDIA_TYPE);
    }

    @Test
    void assumesAboutBlankWhenThereIsNoType() {
        ProblemDetails problem = new ProblemDetails(null, "t", 400, "d", null, "C", "r", null);

        assertEquals(URI.create("about:blank"), problem.type());
        assertEquals(List.of(), problem.errors());
    }

    @Test
    void keepsAnExplicitType() {
        URI type = URI.create("https://example.com/probs/out-of-credit");

        assertEquals(type, new ProblemDetails(type, "t", 403, "d", null, "C", "r", List.of()).type());
    }

    @Test
    void writesEveryMemberWithItsContractName() {
        ProblemDetails problem = new ProblemDetails(
                null, "Solicitud incorrecta", 400, "Revisa los datos.", INSTANCE, "VALIDATION_ERROR", "req-1",
                List.of(new FieldError("size", "Fuera de rango.")));

        Map<String, Object> members = problem.toMap();

        assertEquals(
                List.of("type", "title", "status", "detail", "instance", "code", "requestId", "errors"),
                List.copyOf(members.keySet()));
        assertEquals("about:blank", members.get("type"));
        assertEquals("Solicitud incorrecta", members.get("title"));
        assertEquals(400, members.get("status"));
        assertEquals("Revisa los datos.", members.get("detail"));
        assertEquals("/leases/42", members.get("instance"));
        assertEquals("VALIDATION_ERROR", members.get("code"));
        assertEquals("req-1", members.get("requestId"));
        assertEquals(List.of(Map.of("field", "size", "message", "Fuera de rango.")), members.get("errors"));
    }

    @Test
    void omitsTheInstanceInsteadOfWritingNull() {
        Map<String, Object> members = new ProblemDetails(null, "t", 404, "d", null, "C", "r", null).toMap();

        assertEquals(
                List.of("type", "title", "status", "detail", "code", "requestId", "errors"),
                List.copyOf(members.keySet()));
        assertEquals(List.of(), members.get("errors"));
        assertThrows(UnsupportedOperationException.class, () -> members.put("extra", "x"));
    }

    @Test
    void namesItsExtensionsAsRfc9457Recommends() {
        List<String> extensions = new ProblemDetails(null, "t", 404, "d", INSTANCE, "C", "r", null)
                .toMap().keySet().stream()
                .filter(member -> !STANDARD_MEMBERS.contains(member))
                .toList();

        assertEquals(List.of("code", "requestId", "errors"), extensions);
        extensions.forEach(extension -> assertTrue(extension.matches("[A-Za-z][A-Za-z0-9_]{2,}"), extension));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 599})
    void acceptsEveryErrorStatus(int status) {
        assertEquals(status, new ProblemDetails(null, "t", status, "d", null, "C", "r", null).status());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 200, 302, 399, 600})
    void rejectsStatusesThatAreNotErrors(int status) {
        assertThrows(IllegalArgumentException.class,
                () -> new ProblemDetails(null, "t", status, "d", null, "C", "r", null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresTheTextMembers(String blank) {
        assertThrows(IllegalArgumentException.class,
                () -> new ProblemDetails(null, blank, 400, "d", null, "C", "r", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProblemDetails(null, "t", 400, blank, null, "C", "r", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProblemDetails(null, "t", 400, "d", null, blank, "r", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ProblemDetails(null, "t", 400, "d", null, "C", blank, null));
    }

    @Test
    void doesNotShareTheListOfErrors() {
        List<FieldError> errors = new ArrayList<>();
        ProblemDetails problem = new ProblemDetails(null, "t", 400, "d", null, "C", "r", errors);

        errors.add(new FieldError("page", "x"));

        assertEquals(List.of(), problem.errors());
    }
}
