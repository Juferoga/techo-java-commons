package co.techo.commons.http;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class HeaderNamesTest {

    @Test
    void exposesExactlyTheHeadersOfTheHttpContract() {
        Set<String> declared = Arrays.stream(HeaderNames.class.getDeclaredFields())
                .filter(field -> Modifier.isPublic(field.getModifiers()))
                .map(HeaderNamesTest::read)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of("traceparent", "tracestate", "X-Request-Id", "X-Client", "Remote-User", "Remote-Email",
                        "Remote-Name", "Remote-Groups", "X-Api-Key", "Idempotency-Key"),
                declared);
    }

    private static String read(Field field) {
        try {
            return (String) field.get(null);
        } catch (IllegalAccessException exception) {
            throw new AssertionError(exception);
        }
    }
}
