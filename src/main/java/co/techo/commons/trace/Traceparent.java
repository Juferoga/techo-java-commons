package co.techo.commons.trace;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;
import java.util.random.RandomGenerator;

public record Traceparent(String traceId, String parentId, int flags) {

    private static final String CURRENT_VERSION = "00";
    private static final String FORBIDDEN_VERSION = "ff";
    private static final String DELIMITER = "-";
    private static final int VERSION_LENGTH = 2;
    private static final int TRACE_ID_LENGTH = 32;
    private static final int PARENT_ID_LENGTH = 16;
    private static final int FLAGS_LENGTH = 2;
    private static final int TRACE_ID_START = VERSION_LENGTH + 1;
    private static final int PARENT_ID_START = TRACE_ID_START + TRACE_ID_LENGTH + 1;
    private static final int FLAGS_START = PARENT_ID_START + PARENT_ID_LENGTH + 1;
    private static final int CURRENT_VERSION_LENGTH = FLAGS_START + FLAGS_LENGTH;
    private static final int SAMPLED_FLAG = 0x01;
    private static final int NO_FLAGS = 0x00;
    private static final int MAX_FLAGS = 0xff;
    private static final SecureRandom RANDOM = new SecureRandom();

    public Traceparent {
        if (!isIdentifier(traceId, TRACE_ID_LENGTH)) {
            throw new IllegalArgumentException(
                    "El traceId debe tener 32 caracteres hexadecimales en minúscula y no ser todo ceros");
        }
        if (!isIdentifier(parentId, PARENT_ID_LENGTH)) {
            throw new IllegalArgumentException(
                    "El parentId debe tener 16 caracteres hexadecimales en minúscula y no ser todo ceros");
        }
        if (flags < NO_FLAGS || flags > MAX_FLAGS) {
            throw new IllegalArgumentException("Los flags deben estar entre 0 y 255");
        }
    }

    public static Optional<Traceparent> parse(String headerValue) {
        if (headerValue == null || headerValue.length() < CURRENT_VERSION_LENGTH || !hasDelimiters(headerValue)) {
            return Optional.empty();
        }
        String version = headerValue.substring(0, VERSION_LENGTH);
        String traceId = headerValue.substring(TRACE_ID_START, TRACE_ID_START + TRACE_ID_LENGTH);
        String parentId = headerValue.substring(PARENT_ID_START, PARENT_ID_START + PARENT_ID_LENGTH);
        String flags = headerValue.substring(FLAGS_START, CURRENT_VERSION_LENGTH);
        if (!isLowercaseHex(version) || version.equals(FORBIDDEN_VERSION) || !isLowercaseHex(flags)
                || !isIdentifier(traceId, TRACE_ID_LENGTH) || !isIdentifier(parentId, PARENT_ID_LENGTH)) {
            return Optional.empty();
        }
        boolean currentVersion = version.equals(CURRENT_VERSION);
        if (!hasValidEnding(headerValue, currentVersion)) {
            return Optional.empty();
        }
        int receivedFlags = HexFormat.fromHexDigits(flags);
        int knownFlags = currentVersion ? receivedFlags : receivedFlags & SAMPLED_FLAG;
        return Optional.of(new Traceparent(traceId, parentId, knownFlags));
    }

    public static boolean isValid(String headerValue) {
        return parse(headerValue).isPresent();
    }

    public static Traceparent generate() {
        return generate(RANDOM);
    }

    static Traceparent generate(RandomGenerator random) {
        String traceId = randomIdentifier(random, TRACE_ID_LENGTH);
        String parentId = randomIdentifier(random, PARENT_ID_LENGTH);
        return new Traceparent(traceId, parentId, NO_FLAGS);
    }

    public Traceparent child() {
        return child(RANDOM);
    }

    Traceparent child(RandomGenerator random) {
        String childId = randomIdentifier(random, PARENT_ID_LENGTH);
        while (childId.equals(parentId)) {
            childId = randomIdentifier(random, PARENT_ID_LENGTH);
        }
        return new Traceparent(traceId, childId, flags & SAMPLED_FLAG);
    }

    public boolean sampled() {
        return (flags & SAMPLED_FLAG) == SAMPLED_FLAG;
    }

    public String value() {
        return String.join(DELIMITER, CURRENT_VERSION, traceId, parentId, HexFormat.of().toHexDigits((byte) flags));
    }

    private static boolean hasDelimiters(String headerValue) {
        return headerValue.startsWith(DELIMITER, TRACE_ID_START - 1)
                && headerValue.startsWith(DELIMITER, PARENT_ID_START - 1)
                && headerValue.startsWith(DELIMITER, FLAGS_START - 1);
    }

    private static boolean hasValidEnding(String headerValue, boolean currentVersion) {
        if (headerValue.length() == CURRENT_VERSION_LENGTH) {
            return true;
        }
        return !currentVersion && headerValue.startsWith(DELIMITER, CURRENT_VERSION_LENGTH);
    }

    private static boolean isIdentifier(String candidate, int length) {
        return candidate != null && candidate.length() == length && isLowercaseHex(candidate) && !isAllZeros(candidate);
    }

    private static boolean isLowercaseHex(String candidate) {
        return candidate.chars().allMatch(character ->
                (character >= '0' && character <= '9') || (character >= 'a' && character <= 'f'));
    }

    private static boolean isAllZeros(String candidate) {
        return candidate.chars().allMatch(character -> character == '0');
    }

    private static String randomIdentifier(RandomGenerator random, int length) {
        byte[] bytes = new byte[length / 2];
        String identifier;
        do {
            random.nextBytes(bytes);
            identifier = HexFormat.of().formatHex(bytes);
        } while (isAllZeros(identifier));
        return identifier;
    }
}
