package co.techo.commons.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TraceparentTest {

    private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";
    private static final String PARENT_ID = "00f067aa0ba902b7";
    private static final String SAMPLED = "00-" + TRACE_ID + "-" + PARENT_ID + "-01";
    private static final String NOT_SAMPLED = "00-" + TRACE_ID + "-" + PARENT_ID + "-00";
    private static final String HIGHER_VERSION = "cc-" + TRACE_ID + "-" + PARENT_ID + "-01";

    @Test
    void readsTheSampledExampleOfTheSpecification() {
        Traceparent traceparent = Traceparent.parse(SAMPLED).orElseThrow();

        assertEquals(TRACE_ID, traceparent.traceId());
        assertEquals(PARENT_ID, traceparent.parentId());
        assertEquals(1, traceparent.flags());
        assertTrue(traceparent.sampled());
        assertEquals(SAMPLED, traceparent.value());
    }

    @Test
    void readsTheNotSampledExampleOfTheSpecification() {
        Traceparent traceparent = Traceparent.parse(NOT_SAMPLED).orElseThrow();

        assertFalse(traceparent.sampled());
        assertEquals(NOT_SAMPLED, traceparent.value());
    }

    @Test
    void keepsEveryFlagOfVersionZeroWhenReading() {
        String header = "00-" + TRACE_ID + "-" + PARENT_ID + "-ff";

        assertEquals(header, Traceparent.parse(header).orElseThrow().value());
    }

    @ParameterizedTest
    @CsvSource({"08,false", "09,true", "02,false", "03,true"})
    void masksTheSampledBitInsteadOfComparingTheNumber(String flags, boolean sampled) {
        Traceparent traceparent = Traceparent.parse("00-" + TRACE_ID + "-" + PARENT_ID + "-" + flags).orElseThrow();

        assertEquals(sampled, traceparent.sampled());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "00",
            "garbage",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-0",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-011",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01-",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01-extra",
            " 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01 ",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01\n",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01\r\nSet-Cookie: a=b",
            "00_4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736_00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7_01",
            "000-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e473-000f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e47360-0f067aa0ba902b7-01"
    })
    void rejectsHeadersWithAWrongShape(String header) {
        assertEquals(Optional.empty(), Traceparent.parse(header));
        assertFalse(Traceparent.isValid(header));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ff-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "FF-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "0A-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            "0g-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01",
            ".0-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    })
    void rejectsForbiddenOrUnreadableVersions(String header) {
        assertFalse(Traceparent.isValid(header));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "00-00000000000000000000000000000000-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-0000000000000000-01",
            "cc-00000000000000000000000000000000-00f067aa0ba902b7-01",
            "cc-4bf92f3577b34da6a3ce929d0e0e4736-0000000000000000-01"
    })
    void rejectsIdentifiersMadeOfZeros(String header) {
        assertFalse(Traceparent.isValid(header));
    }

    @Test
    void acceptsIdentifiersWithASingleNonZeroDigit() {
        assertTrue(Traceparent.isValid("00-00000000000000000000000000000001-0000000000000001-00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "00-4BF92F3577B34DA6A3CE929D0E0E4736-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00F067AA0BA902B7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-0A",
            "00-4bf92f3577b34da6a3ce929d0e0e473g-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b -01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-+1",
            "00-4bf92f3577b34da6a3ce929d0e0e473\uff16-00f067aa0ba902b7-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b\u0667-01",
            "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-0\uff11"
    })
    void rejectsAnythingThatIsNotLowercaseAsciiHex(String header) {
        assertFalse(Traceparent.isValid(header));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-", "-what-the-future-will-be-like", "-\r\nSet-Cookie: a=b"})
    void rebuildsHigherVersionsAsVersionZeroIgnoringUnknownFields(String suffix) {
        Traceparent traceparent = Traceparent.parse(HIGHER_VERSION + suffix).orElseThrow();

        assertEquals(SAMPLED, traceparent.value());
    }

    @ParameterizedTest
    @CsvSource({"ff,1", "fe,0", "09,1", "08,0"})
    void keepsOnlyTheSampledFlagOfHigherVersions(String flags, int expected) {
        Traceparent traceparent = Traceparent.parse("01-" + TRACE_ID + "-" + PARENT_ID + "-" + flags).orElseThrow();

        assertEquals(expected, traceparent.flags());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "cc-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01.next",
            "cc-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-012",
            "cc-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-1",
            "cc.4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    })
    void rejectsHigherVersionsThatBreakTheKnownPrefix(String header) {
        assertFalse(Traceparent.isValid(header));
    }

    @Test
    void generatesValidTracesThatStartAsNotSampled() {
        Set<String> traceIds = new HashSet<>();
        for (int attempt = 0; attempt < 100; attempt++) {
            Traceparent generated = Traceparent.generate();
            assertEquals(Optional.of(generated), Traceparent.parse(generated.value()));
            assertFalse(generated.sampled());
            traceIds.add(generated.traceId());
        }

        assertEquals(100, traceIds.size());
    }

    @Test
    void neverGeneratesIdentifiersMadeOfZeros() {
        ScriptedRandom random = new ScriptedRandom(0, 0, 0x11, 0, 0x22);

        Traceparent generated = Traceparent.generate(random);

        assertEquals("11".repeat(16), generated.traceId());
        assertEquals("22".repeat(8), generated.parentId());
        assertTrue(random.isExhausted());
    }

    @Test
    void derivesAChildThatKeepsTheTraceAndChangesTheParent() {
        Traceparent parent = Traceparent.parse(SAMPLED).orElseThrow();

        Traceparent child = parent.child();

        assertEquals(parent.traceId(), child.traceId());
        assertNotEquals(parent.parentId(), child.parentId());
        assertTrue(child.sampled());
        assertTrue(Traceparent.isValid(child.value()));
    }

    @ParameterizedTest
    @CsvSource({"00,0", "01,1", "08,0", "09,1", "ff,1"})
    void clearsUnknownFlagsInTheChild(String flags, int expected) {
        Traceparent parent = Traceparent.parse("00-" + TRACE_ID + "-" + PARENT_ID + "-" + flags).orElseThrow();

        assertEquals(expected, parent.child().flags());
    }

    @Test
    void retriesUntilTheChildIdentifierIsNewAndNotZero() {
        Traceparent parent = new Traceparent(TRACE_ID, "11".repeat(8), 0);
        ScriptedRandom random = new ScriptedRandom(0x11, 0, 0x22);

        assertEquals("22".repeat(8), parent.child(random).parentId());
        assertTrue(random.isExhausted());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"00000000000000000000000000000000", "4BF92F3577B34DA6A3CE929D0E0E4736", "4bf9"})
    void cannotBeBuiltWithAnInvalidTraceId(String traceId) {
        assertThrows(IllegalArgumentException.class, () -> new Traceparent(traceId, PARENT_ID, 0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"0000000000000000", "00F067AA0BA902B7", "00f067aa0ba902b7\n"})
    void cannotBeBuiltWithAnInvalidParentId(String parentId) {
        assertThrows(IllegalArgumentException.class, () -> new Traceparent(TRACE_ID, parentId, 0));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 256})
    void cannotBeBuiltWithFlagsOutsideOneByte(int flags) {
        assertThrows(IllegalArgumentException.class, () -> new Traceparent(TRACE_ID, PARENT_ID, flags));
    }

    @Test
    void writesFlagsWithTwoDigits() {
        assertEquals("00-" + TRACE_ID + "-" + PARENT_ID + "-0a", new Traceparent(TRACE_ID, PARENT_ID, 10).value());
    }
}
