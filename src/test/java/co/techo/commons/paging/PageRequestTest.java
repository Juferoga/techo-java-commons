package co.techo.commons.paging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.techo.commons.error.FieldError;
import co.techo.commons.error.ValidationException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PageRequestTest {

    @Test
    void usesTheDefaultsWhenNothingArrives() {
        assertEquals(new PageRequest(0, 20), PageRequest.of(null, null));
        assertEquals(new PageRequest(0, 20), PageRequest.parse(null, null));
    }

    @Test
    void completesOnlyTheMissingValue() {
        assertEquals(new PageRequest(3, 20), PageRequest.of(3, null));
        assertEquals(new PageRequest(0, 5), PageRequest.of(null, 5));
        assertEquals(new PageRequest(3, 20), PageRequest.parse("3", null));
        assertEquals(new PageRequest(0, 5), PageRequest.parse(null, "5"));
    }

    @ParameterizedTest
    @CsvSource({"0,1", "0,100", "2147483647,100"})
    void acceptsTheLimits(int page, int size) {
        PageRequest request = new PageRequest(page, size);

        assertEquals(page, request.page());
        assertEquals(size, request.size());
        assertEquals(request, PageRequest.parse(Integer.toString(page), Integer.toString(size)));
    }

    @ParameterizedTest
    @CsvSource({"-1,20,page", "-2147483648,20,page", "0,0,size", "0,-1,size", "0,101,size", "0,2147483647,size"})
    void rejectsValuesOutOfRange(int page, int size, String field) {
        ValidationException exception = assertThrows(ValidationException.class, () -> PageRequest.of(page, size));

        assertEquals(List.of(field), fieldsOf(exception));
        assertEquals(400, exception.status());
    }

    @Test
    void reportsBothFieldsAtOnce() {
        ValidationException exception = assertThrows(ValidationException.class, () -> PageRequest.parse("x", "1000"));

        assertEquals(
                List.of(
                        new FieldError("page", "Debe ser un número entero desde 0."),
                        new FieldError("size", "Debe ser un número entero entre 1 y 100.")),
                exception.errors());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "-1", "+5", " 5", "5 ", "5\n", "1.5", "1e2", "0x10", "abc", "NaN", "5,6",
            "2147483648", "9999999999", "4294967296", "99999999999999999999",
            "\u0665", "\uff15"
    })
    void rejectsTextThatIsNotAPlainAsciiNumber(String text) {
        assertEquals(List.of("page"), fieldsOf(
                assertThrows(ValidationException.class, () -> PageRequest.parse(text, "20"))));
        assertEquals(List.of("size"), fieldsOf(
                assertThrows(ValidationException.class, () -> PageRequest.parse("0", text))));
    }

    @Test
    void calculatesTheOffsetWithoutOverflowing() {
        assertEquals(0L, new PageRequest(0, 20).offset());
        assertEquals(60L, new PageRequest(3, 20).offset());
        assertEquals(214_748_364_700L, new PageRequest(Integer.MAX_VALUE, 100).offset());
    }

    private static List<String> fieldsOf(ValidationException exception) {
        return exception.errors().stream().map(FieldError::field).toList();
    }
}
