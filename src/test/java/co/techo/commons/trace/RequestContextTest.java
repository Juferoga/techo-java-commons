package co.techo.commons.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.techo.commons.http.ClientKind;
import co.techo.commons.http.HeaderNames;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RequestContextTest {

    private static final String TRACEPARENT = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
    private static final String TRACESTATE = "rojo=00f067aa0ba902b7";
    private static final String REQUEST_ID = "3f0c6a1e-9b2d-4c57-8a41-6f2d9c0b7e15";

    @Test
    void keepsEveryValidHeader() {
        RequestContext context = from(Map.of(
                HeaderNames.REQUEST_ID, REQUEST_ID,
                HeaderNames.TRACEPARENT, TRACEPARENT,
                HeaderNames.TRACESTATE, TRACESTATE,
                HeaderNames.CLIENT, "bot"));

        assertEquals(REQUEST_ID, context.requestId());
        assertEquals(TRACEPARENT, context.traceparent().value());
        assertEquals(Optional.of(TRACESTATE), context.tracestate());
        assertEquals(Optional.of(ClientKind.BOT), context.client());
    }

    @Test
    void generatesWhatIsMissing() {
        RequestContext context = from(Map.of());

        assertEquals(context.requestId(), UUID.fromString(context.requestId()).toString());
        assertTrue(Traceparent.isValid(context.traceparent().value()));
        assertEquals(Optional.empty(), context.tracestate());
        assertEquals(Optional.empty(), context.client());
    }

    @Test
    void generatesDifferentValuesForEveryRequest() {
        RequestContext first = from(Map.of());
        RequestContext second = from(Map.of());

        assertNotEquals(first.requestId(), second.requestId());
        assertNotEquals(first.traceparent().traceId(), second.traceparent().traceId());
    }

    @Test
    void worksWithACaseInsensitiveLookup() {
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        headers.put("x-request-id", REQUEST_ID);
        headers.put("Traceparent", TRACEPARENT);

        RequestContext context = RequestContext.from(headers::get);

        assertEquals(REQUEST_ID, context.requestId());
        assertEquals(TRACEPARENT, context.traceparent().value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "abc.DEF_123-x", "550e8400-e29b-41d4-a716-446655440000"})
    void acceptsWellFormedRequestIds(String requestId) {
        assertEquals(requestId, from(Map.of(HeaderNames.REQUEST_ID, requestId)).requestId());
    }

    @Test
    void acceptsRequestIdsOfUpToOneHundredAndTwentyEightCharacters() {
        String longest = "a".repeat(128);

        assertEquals(longest, from(Map.of(HeaderNames.REQUEST_ID, longest)).requestId());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "id with spaces",
            " leading",
            "trailing ",
            "line\nbreak",
            "trailing-newline\n",
            "id\r\nSet-Cookie: session=stolen",
            "id\u2028next",
            "nul\u0000byte",
            "escape\u001b[31m",
            "first,second",
            "quoted\"",
            "<script>",
            "../../etc/passwd",
            "${jndi:ldap}",
            "identificación",
            "\uff11\uff12\uff13"
    })
    void replacesHostileRequestIds(String hostile) {
        Map<String, String> headers = new HashMap<>();
        headers.put(HeaderNames.REQUEST_ID, hostile);

        String requestId = RequestContext.from(headers::get).requestId();

        assertNotEquals(hostile, requestId);
        assertTrue(RequestContext.isValidRequestId(requestId));
    }

    @ParameterizedTest
    @ValueSource(ints = {129, 10_000, 1_000_000})
    void replacesHugeRequestIds(int length) {
        String requestId = from(Map.of(HeaderNames.REQUEST_ID, "a".repeat(length))).requestId();

        assertEquals(36, requestId.length());
    }

    @Test
    void replacesAMalformedTraceparentAndDropsItsTracestate() {
        String malformed = TRACEPARENT.toUpperCase();

        RequestContext context = from(Map.of(
                HeaderNames.TRACEPARENT, malformed,
                HeaderNames.TRACESTATE, TRACESTATE));

        assertNotEquals("4bf92f3577b34da6a3ce929d0e0e4736", context.traceparent().traceId());
        assertEquals(Optional.empty(), context.tracestate());
    }

    @Test
    void dropsATracestateThatArrivesWithoutTraceparent() {
        assertEquals(Optional.empty(), from(Map.of(HeaderNames.TRACESTATE, TRACESTATE)).tracestate());
    }

    @Test
    void keepsTheTraceparentWhenOnlyTheTracestateIsInvalid() {
        RequestContext context = from(Map.of(
                HeaderNames.TRACEPARENT, TRACEPARENT,
                HeaderNames.TRACESTATE, "Invalid\r\n=1"));

        assertEquals(TRACEPARENT, context.traceparent().value());
        assertEquals(Optional.empty(), context.tracestate());
    }

    @Test
    void discardsAnOversizedTracestateAndKeepsTheTraceparent() {
        String oversized = "a=" + "v".repeat(256) + ",b=" + "v".repeat(252);

        RequestContext context = from(Map.of(
                HeaderNames.TRACEPARENT, TRACEPARENT,
                HeaderNames.TRACESTATE, oversized));

        assertEquals(513, oversized.length());
        assertEquals(TRACEPARENT, context.traceparent().value());
        assertEquals(Optional.empty(), context.tracestate());
        assertEquals(Optional.empty(),
                new RequestContext(REQUEST_ID, context.traceparent(), Optional.of(oversized), Optional.empty())
                        .tracestate());
    }

    @Test
    void keepsTheTracestateOfAHigherVersion() {
        RequestContext context = from(Map.of(
                HeaderNames.TRACEPARENT, "01-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01-more",
                HeaderNames.TRACESTATE, TRACESTATE));

        assertEquals(TRACEPARENT, context.traceparent().value());
        assertEquals(Optional.of(TRACESTATE), context.tracestate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "WEB", "mobile", "web\r\n", "web, admin"})
    void ignoresUnknownClients(String client) {
        assertEquals(Optional.empty(), from(Map.of(HeaderNames.CLIENT, client)).client());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"line\nbreak", "with space"})
    void cannotBeBuiltWithAnInvalidRequestId(String requestId) {
        assertFalse(RequestContext.isValidRequestId(requestId));
        assertThrows(IllegalArgumentException.class,
                () -> new RequestContext(requestId, Traceparent.generate(), Optional.empty(), Optional.empty()));
    }

    @Test
    void cannotBeBuiltWithNullComponents() {
        Traceparent traceparent = Traceparent.generate();

        assertThrows(NullPointerException.class,
                () -> new RequestContext(REQUEST_ID, null, Optional.empty(), Optional.empty()));
        assertThrows(NullPointerException.class,
                () -> new RequestContext(REQUEST_ID, traceparent, null, Optional.empty()));
        assertThrows(NullPointerException.class,
                () -> new RequestContext(REQUEST_ID, traceparent, Optional.empty(), null));
    }

    @Test
    void neverHoldsATracestateThatCouldNotBePropagated() {
        RequestContext hostile = new RequestContext(
                REQUEST_ID, Traceparent.generate(), Optional.of("a=1\r\nX-Api-Key: stolen"), Optional.empty());
        RequestContext untidy = new RequestContext(
                REQUEST_ID, Traceparent.generate(), Optional.of(" a=1 , b=2 "), Optional.empty());

        assertEquals(Optional.empty(), hostile.tracestate());
        assertEquals(Optional.of("a=1,b=2"), untidy.tracestate());
    }

    private static RequestContext from(Map<String, String> headers) {
        Map<String, String> copy = new HashMap<>(headers);
        return RequestContext.from(copy::get);
    }
}
