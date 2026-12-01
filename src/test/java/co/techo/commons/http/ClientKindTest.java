package co.techo.commons.http;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ClientKindTest {

    @Test
    void usesTheValuesOfTheHttpContract() {
        List<String> values = Arrays.stream(ClientKind.values()).map(ClientKind::value).toList();

        assertEquals(List.of("web", "admin", "bot", "job"), values);
    }

    @ParameterizedTest
    @EnumSource
    void parsesItsOwnValue(ClientKind kind) {
        assertEquals(Optional.of(kind), ClientKind.parse(kind.value()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"WEB", "Web", " web", "web ", "web\n", "web,bot", "mobile"})
    void rejectsAnyOtherValue(String headerValue) {
        assertEquals(Optional.empty(), ClientKind.parse(headerValue));
    }
}
