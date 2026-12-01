package co.techo.commons.http;

import java.util.Arrays;
import java.util.Optional;

public enum ClientKind {

    WEB("web"),
    ADMIN("admin"),
    BOT("bot"),
    JOB("job");

    private final String value;

    ClientKind(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<ClientKind> parse(String headerValue) {
        return Arrays.stream(values())
                .filter(kind -> kind.value.equals(headerValue))
                .findFirst();
    }
}
