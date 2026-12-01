package co.techo.commons.events;

import co.techo.commons.trace.RequestContext;
import co.techo.commons.trace.Traceparent;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record EventEnvelope<T>(
        UUID eventId,
        String eventType,
        int version,
        OffsetDateTime occurredAt,
        String requestId,
        String traceparent,
        String source,
        T data) {

    public static final int INITIAL_VERSION = 1;

    private static final String JACKSON_OBJECT_NODE = "com.fasterxml.jackson.databind.node.ObjectNode";
    private static final Pattern EVENT_TYPE = Pattern.compile("[a-z]+(-[a-z]+)*(\\.[a-z]+(-[a-z]+)*)+");

    public EventEnvelope {
        Objects.requireNonNull(eventId, "El eventId es obligatorio");
        if (eventType == null || !EVENT_TYPE.matcher(eventType).matches()) {
            throw new IllegalArgumentException(
                    "El eventType debe tener palabras en minúscula separadas por puntos, como lease.created");
        }
        if (version < INITIAL_VERSION) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        Objects.requireNonNull(occurredAt, "El occurredAt es obligatorio");
        if (!RequestContext.isValidRequestId(requestId)) {
            throw new IllegalArgumentException("El requestId debe tener la forma de X-Request-Id");
        }
        if (!Traceparent.isValid(traceparent)) {
            throw new IllegalArgumentException("El traceparent no es válido");
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("El source es obligatorio");
        }
        Objects.requireNonNull(data, "El data es obligatorio");
        if (!isObject(data)) {
            throw new IllegalArgumentException(
                    "El data debe ser un objeto: un mapa, un registro o un ObjectNode de Jackson");
        }
    }

    public static <T> EventEnvelope<T> create(
            String eventType, String source, T data, RequestContext context, Clock clock) {
        return new EventEnvelope<>(
                UUID.randomUUID(),
                eventType,
                INITIAL_VERSION,
                OffsetDateTime.now(clock),
                context.requestId(),
                context.traceparent().child().value(),
                source,
                data);
    }

    private static boolean isObject(Object data) {
        return data instanceof Map<?, ?>
                || data.getClass().isRecord()
                || data.getClass().getName().equals(JACKSON_OBJECT_NODE);
    }
}
