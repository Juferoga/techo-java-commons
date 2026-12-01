package co.techo.commons.trace;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

final class Tracestate {

    static final int MAX_LENGTH = 512;

    private static final int MAX_MEMBERS = 32;
    private static final String MEMBER_SEPARATOR = ",";
    private static final char KEY_VALUE_SEPARATOR = '=';
    private static final Pattern KEY = Pattern.compile(
            "[a-z][a-z0-9_*/-]{0,255}|[a-z0-9][a-z0-9_*/-]{0,240}@[a-z][a-z0-9_*/-]{0,13}");
    private static final Pattern VALUE = Pattern.compile(
            "[\\x20-\\x2b\\x2d-\\x3c\\x3e-\\x7e]{0,255}[\\x21-\\x2b\\x2d-\\x3c\\x3e-\\x7e]");

    private Tracestate() {
    }

    static Optional<String> normalize(String headerValue) {
        if (headerValue == null || headerValue.length() > MAX_LENGTH) {
            return Optional.empty();
        }
        String[] candidates = headerValue.split(MEMBER_SEPARATOR, -1);
        if (candidates.length > MAX_MEMBERS) {
            return Optional.empty();
        }
        List<String> members = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (String candidate : candidates) {
            String member = trimSpacesAndTabs(candidate);
            if (member.isEmpty()) {
                continue;
            }
            int separator = member.indexOf(KEY_VALUE_SEPARATOR);
            if (separator < 0) {
                return Optional.empty();
            }
            String key = member.substring(0, separator);
            String value = member.substring(separator + 1);
            if (!KEY.matcher(key).matches() || !VALUE.matcher(value).matches() || !keys.add(key)) {
                return Optional.empty();
            }
            members.add(member);
        }
        return members.isEmpty() ? Optional.empty() : Optional.of(String.join(MEMBER_SEPARATOR, members));
    }

    private static String trimSpacesAndTabs(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && isSpaceOrTab(text.charAt(start))) {
            start++;
        }
        while (end > start && isSpaceOrTab(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static boolean isSpaceOrTab(char character) {
        return character == ' ' || character == '\t';
    }
}
