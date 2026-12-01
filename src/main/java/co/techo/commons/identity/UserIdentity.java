package co.techo.commons.identity;

import co.techo.commons.http.HeaderNames;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public record UserIdentity(String userId, String email, String name, Set<String> groups) {

    private static final Pattern USER_ID = Pattern.compile("[\\x21-\\x2b\\x2d-\\x7e]{1,128}");
    private static final String GROUP_SEPARATOR = ",";
    private static final char FIRST_PRINTABLE = 0x20;
    private static final char DELETE = 0x7f;
    private static final char LINE_SEPARATOR = 0x2028;
    private static final char PARAGRAPH_SEPARATOR = 0x2029;

    public UserIdentity {
        if (!isValidUserId(userId)) {
            throw new IllegalArgumentException(
                    "El userId admite de 1 a 128 caracteres ASCII visibles, sin comas ni espacios");
        }
        if (!isSingleLine(email) || !isSingleLine(name)) {
            throw new IllegalArgumentException(
                    "El correo y el nombre no pueden ser nulos ni tener caracteres de control");
        }
        groups = Set.copyOf(groups);
        if (!areValidGroups(groups)) {
            throw new IllegalArgumentException("Los grupos no pueden estar vacíos ni tener caracteres de control");
        }
    }

    public static Optional<UserIdentity> from(Function<String, String> headerLookup) {
        String userId = headerLookup.apply(HeaderNames.REMOTE_USER);
        String email = Objects.requireNonNullElse(headerLookup.apply(HeaderNames.REMOTE_EMAIL), "");
        String name = Objects.requireNonNullElse(headerLookup.apply(HeaderNames.REMOTE_NAME), "");
        Set<String> groups = parseGroups(headerLookup.apply(HeaderNames.REMOTE_GROUPS));
        if (!isValidUserId(userId) || !isSingleLine(email) || !isSingleLine(name) || !areValidGroups(groups)) {
            return Optional.empty();
        }
        return Optional.of(new UserIdentity(userId, email, name, groups));
    }

    public boolean hasGroup(String group) {
        return groups.contains(group);
    }

    private static Set<String> parseGroups(String headerValue) {
        if (headerValue == null) {
            return Set.of();
        }
        return Arrays.stream(headerValue.split(GROUP_SEPARATOR))
                .map(UserIdentity::trimSpacesAndTabs)
                .filter(group -> !group.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static boolean isValidUserId(String candidate) {
        return candidate != null && USER_ID.matcher(candidate).matches();
    }

    private static boolean areValidGroups(Set<String> candidates) {
        return candidates.stream().allMatch(group -> !group.isBlank() && isSingleLine(group));
    }

    private static boolean isSingleLine(String candidate) {
        return candidate != null && candidate.chars().noneMatch(UserIdentity::isAsciiControlOrLineBreak);
    }

    private static boolean isAsciiControlOrLineBreak(int character) {
        return character < FIRST_PRINTABLE
                || character == DELETE
                || character == LINE_SEPARATOR
                || character == PARAGRAPH_SEPARATOR;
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
