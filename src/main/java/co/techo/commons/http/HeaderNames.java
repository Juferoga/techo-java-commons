package co.techo.commons.http;

public final class HeaderNames {

    public static final String TRACEPARENT = "traceparent";
    public static final String TRACESTATE = "tracestate";
    public static final String REQUEST_ID = "X-Request-Id";
    public static final String CLIENT = "X-Client";
    public static final String REMOTE_USER = "Remote-User";
    public static final String REMOTE_EMAIL = "Remote-Email";
    public static final String REMOTE_NAME = "Remote-Name";
    public static final String REMOTE_GROUPS = "Remote-Groups";
    public static final String API_KEY = "X-Api-Key";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private HeaderNames() {
    }
}
