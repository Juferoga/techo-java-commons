package co.techo.commons.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.techo.commons.http.ClientKind;
import co.techo.commons.trace.RequestContext;
import co.techo.commons.trace.Traceparent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EventEnvelopeTest {

    private static final UUID EVENT_ID = UUID.fromString("0b9c1f52-7a64-4d1e-9c3a-2f8b5d6e7a10");
    private static final OffsetDateTime OCCURRED_AT = OffsetDateTime.parse("2026-12-01T10:15:30-05:00");
    private static final String TRACEPARENT = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
    private static final Map<String, Object> DATA = Map.of("leaseId", "d6c1");

    private record LeaseData(String leaseId) {
    }

    private static final class PlainData {

        private final String leaseId = "d6c1";

        @Override
        public String toString() {
            return leaseId;
        }
    }

    @Test
    void namesItsComponentsAsTheMessagingContract() {
        List<String> components = Arrays.stream(EventEnvelope.class.getRecordComponents())
                .map(RecordComponent::getName)
                .toList();

        assertEquals(
                List.of("eventId", "eventType", "version", "occurredAt", "requestId", "traceparent", "source", "data"),
                components);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "lease.created", "invoice.issued", "invoice.overdue", "payment.registered", "receipt.requested",
            "receipt.generated", "receipt.failed", "receipt.ready", "maintenance.created",
            "maintenance.assigned", "maintenance.closed", "rent.reminder-due"
    })
    void acceptsEveryEventTypeOfTheRoutes(String eventType) {
        assertEquals(eventType, envelope(eventType, 1, "req-1", TRACEPARENT, "contracts").eventType());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"lease", "Lease.created", "lease.Created", "lease..created", ".created", "lease.",
            "lease created", "lease.created\n", "rent.reminder_due", "rent.-due"})
    void rejectsMalformedEventTypes(String eventType) {
        assertThrows(IllegalArgumentException.class,
                () -> envelope(eventType, 1, "req-1", TRACEPARENT, "contracts"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void startsAtVersionOne(int version) {
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", version, "req-1", TRACEPARENT, "contracts"));
    }

    @Test
    void acceptsLaterVersions() {
        assertEquals(2, envelope("lease.created", 2, "req-1", TRACEPARENT, "contracts").version());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresRequestIdAndSource(String blank) {
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", 1, blank, TRACEPARENT, "contracts"));
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", 1, "req-1", TRACEPARENT, blank));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "peticion-de-ejemplo", "abc.DEF_123", "3f0c6a1e-9b2d-4c57-8a41-6f2d9c0b7e15"})
    void acceptsRequestIdsWithTheShapeOfTheHeader(String requestId) {
        assertEquals(requestId, envelope("lease.created", 1, requestId, TRACEPARENT, "contracts").requestId());
    }

    @Test
    void limitsTheRequestIdLikeTheHeader() {
        String longest = "a".repeat(128);

        assertEquals(longest, envelope("lease.created", 1, longest, TRACEPARENT, "contracts").requestId());
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", 1, longest + "a", TRACEPARENT, "contracts"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", " padded", "padded ", "line\nbreak", "trailing\n", "first,second",
            "colon:separated", "slash/separated", "plus+sign"})
    void rejectsRequestIdsWithoutTheShapeOfTheHeader(String requestId) {
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", 1, requestId, TRACEPARENT, "contracts"));
    }

    @ParameterizedTest
    @MethodSource("objects")
    void acceptsDataThatIsAnObject(Object data) {
        assertEquals(data, envelopeWith(data).data());
    }

    static Stream<Object> objects() {
        return Stream.of(
                Map.of(),
                DATA,
                new HashMap<>(DATA),
                new LeaseData("d6c1"),
                JsonNodeFactory.instance.objectNode(),
                JsonNodeFactory.instance.objectNode().put("leaseId", "d6c1"));
    }

    @Test
    void acceptsTheStoredPayloadAsARelayReadsItBack() throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode stored = mapper.readTree(mapper.writeValueAsString(Map.of("leaseId", "d6c1")));

        assertEquals(stored, envelopeWith(stored).data());
    }

    @ParameterizedTest
    @MethodSource("valuesThatAreNotObjects")
    void rejectsDataThatIsNotAnObject(Object data) {
        assertThrows(IllegalArgumentException.class, () -> envelopeWith(data));
    }

    @Test
    void rejectsArraysEvenWhenTheyHoldObjects() {
        List<Object> arrays = List.of(new int[0], new byte[] {1}, new String[0], new Object[] {DATA});

        arrays.forEach(array -> assertThrows(IllegalArgumentException.class, () -> envelopeWith(array)));
    }

    static Stream<Object> valuesThatAreNotObjects() {
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        return Stream.of(
                "text",
                "{}",
                new StringBuilder("{}"),
                'a',
                1,
                1L,
                1.5,
                BigDecimal.ONE,
                true,
                List.of(),
                List.of(DATA),
                Set.of(DATA),
                new ArrayDeque<>(),
                Optional.of(DATA),
                UUID.randomUUID(),
                Instant.EPOCH,
                ClientKind.WEB,
                new Object(),
                new PlainData(),
                nodes.arrayNode(),
                nodes.textNode("{}"),
                nodes.numberNode(1),
                nodes.booleanNode(true),
                nodes.nullNode(),
                nodes.missingNode(),
                nodes.pojoNode(DATA));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"trace", "00-00000000000000000000000000000000-00f067aa0ba902b7-01"})
    void requiresAValidTraceparent(String traceparent) {
        assertThrows(IllegalArgumentException.class,
                () -> envelope("lease.created", 1, "req-1", traceparent, "contracts"));
    }

    @Test
    void requiresIdentifierDateAndData() {
        assertThrows(NullPointerException.class, () -> new EventEnvelope<>(
                null, "lease.created", 1, OCCURRED_AT, "r", TRACEPARENT, "contracts", DATA));
        assertThrows(NullPointerException.class, () -> new EventEnvelope<>(
                EVENT_ID, "lease.created", 1, null, "r", TRACEPARENT, "contracts", DATA));
        assertThrows(NullPointerException.class, () -> new EventEnvelope<>(
                EVENT_ID, "lease.created", 1, OCCURRED_AT, "r", TRACEPARENT, "contracts", null));
    }

    @Test
    void createsAnEventFromTheRequestThatCausedIt() {
        RequestContext context = new RequestContext(
                "req-1", Traceparent.parse(TRACEPARENT).orElseThrow(), Optional.empty(), Optional.empty());
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T15:15:30Z"), ZoneId.of("America/Bogota"));

        EventEnvelope<Map<String, Object>> event =
                EventEnvelope.create("lease.created", "contracts", DATA, context, clock);

        Traceparent traceparent = Traceparent.parse(event.traceparent()).orElseThrow();
        assertEquals(1, event.version());
        assertEquals(OCCURRED_AT, event.occurredAt());
        assertEquals("req-1", event.requestId());
        assertEquals("contracts", event.source());
        assertEquals(DATA, event.data());
        assertEquals(context.traceparent().traceId(), traceparent.traceId());
        assertNotEquals(context.traceparent().parentId(), traceparent.parentId());
        assertNotEquals(
                event.eventId(),
                EventEnvelope.create("lease.created", "contracts", DATA, context, clock).eventId());
    }

    private static EventEnvelope<Object> envelopeWith(Object data) {
        return new EventEnvelope<>(
                EVENT_ID, "lease.created", 1, OCCURRED_AT, "req-1", TRACEPARENT, "contracts", data);
    }

    private static EventEnvelope<Map<String, Object>> envelope(
            String eventType, int version, String requestId, String traceparent, String source) {
        return new EventEnvelope<>(
                EVENT_ID, eventType, version, OCCURRED_AT, requestId, traceparent, source, DATA);
    }
}
