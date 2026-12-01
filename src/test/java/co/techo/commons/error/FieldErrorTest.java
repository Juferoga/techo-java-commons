package co.techo.commons.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FieldErrorTest {

    @Test
    void holdsTheFieldAndItsMessage() {
        FieldError error = new FieldError("rentAmount", "Debe ser positivo.");

        assertEquals("rentAmount", error.field());
        assertEquals("Debe ser positivo.", error.message());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresBothValues(String blank) {
        assertThrows(IllegalArgumentException.class, () -> new FieldError(blank, "Mensaje"));
        assertThrows(IllegalArgumentException.class, () -> new FieldError("campo", blank));
    }
}
