package co.techo.commons.error;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ProblemDetails(
        URI type,
        String title,
        int status,
        String detail,
        URI instance,
        String code,
        String requestId,
        List<FieldError> errors) {

    public static final String MEDIA_TYPE = "application/problem+json";
    public static final URI BLANK_TYPE = URI.create("about:blank");

    private static final int FIRST_ERROR_STATUS = 400;
    private static final int LAST_ERROR_STATUS = 599;

    public ProblemDetails {
        type = Objects.requireNonNullElse(type, BLANK_TYPE);
        requireText(title, "title");
        requireText(detail, "detail");
        requireText(code, "code");
        requireText(requestId, "requestId");
        if (status < FIRST_ERROR_STATUS || status > LAST_ERROR_STATUS) {
            throw new IllegalArgumentException("El status debe ser un código de error entre 400 y 599");
        }
        errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> members = new LinkedHashMap<>();
        members.put("type", type.toString());
        members.put("title", title);
        members.put("status", status);
        members.put("detail", detail);
        if (instance != null) {
            members.put("instance", instance.toString());
        }
        members.put("code", code);
        members.put("requestId", requestId);
        members.put("errors", errors.stream()
                .map(error -> Map.of("field", error.field(), "message", error.message()))
                .toList());
        return Collections.unmodifiableMap(members);
    }

    private static void requireText(String value, String member) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("El miembro " + member + " es obligatorio");
        }
    }
}
