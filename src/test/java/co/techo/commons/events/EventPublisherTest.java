package co.techo.commons.events;

import static org.junit.jupiter.api.Assertions.assertEquals;

import co.techo.commons.trace.RequestContext;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EventPublisherTest {

    private record ReceiptData(String receiptId) {
    }

    @Test
    void canBeImplementedByAnyAdapterForAnyKindOfData() {
        List<EventEnvelope<?>> published = new ArrayList<>();
        EventPublisher publisher = published::add;
        RequestContext context = RequestContext.from(header -> null);
        EventEnvelope<Map<String, String>> map = EventEnvelope.create(
                "receipt.failed", "receipts", Map.of("reason", "sin datos"), context, Clock.systemUTC());
        EventEnvelope<ReceiptData> typed = EventEnvelope.create(
                "receipt.ready", "payments", new ReceiptData("1"), context, Clock.systemUTC());

        publisher.publish(map);
        publisher.publish(typed);

        assertEquals(List.of(map, typed), published);
    }
}
