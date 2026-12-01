package co.techo.commons.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TracestateTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "rojo=00f067aa0ba902b7",
            "rojo=00f067aa0ba902b7,congo=t61rcWkgMzE",
            "a_b-c*d/e=1",
            "tenant@vendor=1",
            "1tenant@vendor=1",
            "key= leading space",
            "key=!\"#$%&'()*+-./:;<>?@[\\]^_`{|}~"
    })
    void keepsValidHeaders(String header) {
        assertEquals(Optional.of(header), Tracestate.normalize(header));
    }

    @Test
    void removesSpacesTabsAndEmptyMembersAroundTheEntries() {
        assertEquals(Optional.of("a=1,b=2"), Tracestate.normalize(" \ta=1 \t, , ,\tb=2 ,"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ",", " , \t,"})
    void returnsNothingWhenThereAreNoEntries(String header) {
        assertEquals(Optional.empty(), Tracestate.normalize(header));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "novalue",
            "=1",
            "key=",
            "Key=1",
            "1key=1",
            "ke y=1",
            "tenant@1vendor=1",
            "tenant@=1",
            "@vendor=1",
            "a@b@c=1",
            "key=a=b",
            "key=line\nbreak",
            "key=carriage\rreturn",
            "key=1\r\n",
            "key=in\tside",
            "key=ñ",
            "key=\u007f",
            "a=1,a=2",
            "a=1,broken",
            "a=1;b=2\u0000"
    })
    void discardsTheWholeHeaderWhenAnEntryIsInvalid(String header) {
        assertEquals(Optional.empty(), Tracestate.normalize(header));
    }

    @Test
    void acceptsThirtyTwoMembersAndRejectsThirtyThree() {
        assertEquals(Optional.of(numberedEntries(32)), Tracestate.normalize(numberedEntries(32)));
        assertEquals(Optional.empty(), Tracestate.normalize(numberedEntries(33)));
    }

    @Test
    void countsEmptyMembersInTheLimit() {
        assertEquals(Optional.of("a=1"), Tracestate.normalize("a=1" + ",".repeat(31)));
        assertEquals(Optional.empty(), Tracestate.normalize("a=1" + ",".repeat(32)));
    }

    @Test
    void appliesTheLengthLimitsOfKeysAndValues() {
        assertAccepted("k".repeat(256) + "=1");
        assertRejected("k".repeat(257) + "=1");
        assertAccepted("t".repeat(241) + "@vendor=1");
        assertRejected("t".repeat(242) + "@vendor=1");
        assertAccepted("tenant@" + "s".repeat(14) + "=1");
        assertRejected("tenant@" + "s".repeat(15) + "=1");
        assertAccepted("k=" + "v".repeat(256));
        assertRejected("k=" + "v".repeat(257));
    }

    @Test
    void keepsAHeaderThatMeasuresExactlyTheLimit() {
        String header = String.join(",", entry("a", 128), entry("b", 128), entry("c", 128), entry("d", 125));

        assertEquals(512, header.length());
        assertAccepted(header);
    }

    @Test
    void discardsTheWholeHeaderOneCharacterAboveTheLimitInsteadOfTrimmingIt() {
        String header = String.join(",", entry("a", 128), entry("b", 128), entry("c", 128), entry("d", 126));

        assertEquals(513, header.length());
        assertRejected(header);
    }

    @Test
    void discardsShortEntriesThatTravelWithALargeOne() {
        String header = String.join(",", "a=1", entry("large", 256), entry("y", 250), "z=1");

        assertEquals(515, header.length());
        assertRejected(header);
    }

    @Test
    void measuresTheHeaderAsItArrivesWithItsSpacesAndEmptyMembers() {
        String atTheLimit = "a=1" + " ".repeat(508) + ",";

        assertEquals(512, atTheLimit.length());
        assertEquals(Optional.of("a=1"), Tracestate.normalize(atTheLimit));
        assertRejected(atTheLimit + " ");
    }

    @Test
    void discardsHugeHeaders() {
        assertRejected("a=1" + ",".repeat(1_000_000));
    }

    private static void assertAccepted(String header) {
        assertEquals(Optional.of(header), Tracestate.normalize(header));
    }

    private static void assertRejected(String header) {
        assertEquals(Optional.empty(), Tracestate.normalize(header));
    }

    private static String entry(String key, int length) {
        return key + "=" + "v".repeat(length - key.length() - 1);
    }

    private static String numberedEntries(int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> "k" + index + "=1")
                .collect(Collectors.joining(","));
    }
}
