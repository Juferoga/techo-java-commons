package co.techo.commons.trace;

import co.techo.commons.http.ClientKind;
import co.techo.commons.http.HeaderNames;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;

public record RequestContext(
        String requestId,
        Traceparent traceparent,
        Optional<String> tracestate,
        Optional<ClientKind> client) {

    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    public RequestContext {
        if (!isValidRequestId(requestId)) {
            throw new IllegalArgumentException(
                    "El requestId admite de 1 a 128 letras ASCII, dígitos, puntos, guiones y guiones bajos");
        }
        Objects.requireNonNull(traceparent, "El traceparent es obligatorio");
        Objects.requireNonNull(tracestate, "El tracestate no puede ser nulo");
        Objects.requireNonNull(client, "El cliente no puede ser nulo");
        tracestate = tracestate.flatMap(Tracestate::normalize);
    }

    public static RequestContext from(Function<String, String> headerLookup) {
        String receivedRequestId = headerLookup.apply(HeaderNames.REQUEST_ID);
        String requestId = isValidRequestId(receivedRequestId) ? receivedRequestId : UUID.randomUUID().toString();
        Optional<Traceparent> receivedTraceparent = Traceparent.parse(headerLookup.apply(HeaderNames.TRACEPARENT));
        Optional<String> tracestate = receivedTraceparent.flatMap(
                ignored -> Optional.ofNullable(headerLookup.apply(HeaderNames.TRACESTATE)));
        Optional<ClientKind> client = ClientKind.parse(headerLookup.apply(HeaderNames.CLIENT));
        return new RequestContext(
                requestId, receivedTraceparent.orElseGet(Traceparent::generate), tracestate, client);
    }

    public static boolean isValidRequestId(String candidate) {
        return candidate != null && REQUEST_ID.matcher(candidate).matches();
    }
}
