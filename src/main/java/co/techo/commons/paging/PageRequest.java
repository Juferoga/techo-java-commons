package co.techo.commons.paging;

import co.techo.commons.error.FieldError;
import co.techo.commons.error.ValidationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public record PageRequest(int page, int size) {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 100;

    private static final int UNREADABLE = -1;
    private static final Pattern ASCII_NUMBER = Pattern.compile("[0-9]{1,10}");

    public PageRequest {
        List<FieldError> errors = new ArrayList<>();
        if (page < DEFAULT_PAGE) {
            errors.add(new FieldError("page", "Debe ser un número entero desde 0."));
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            errors.add(new FieldError("size", "Debe ser un número entero entre 1 y 100."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static PageRequest of(Integer page, Integer size) {
        return new PageRequest(
                Objects.requireNonNullElse(page, DEFAULT_PAGE),
                Objects.requireNonNullElse(size, DEFAULT_SIZE));
    }

    public static PageRequest parse(String page, String size) {
        return new PageRequest(parseNumber(page, DEFAULT_PAGE), parseNumber(size, DEFAULT_SIZE));
    }

    public long offset() {
        return (long) page * size;
    }

    private static int parseNumber(String text, int fallback) {
        if (text == null) {
            return fallback;
        }
        if (!ASCII_NUMBER.matcher(text).matches()) {
            return UNREADABLE;
        }
        long number = Long.parseLong(text);
        return number > Integer.MAX_VALUE ? UNREADABLE : (int) number;
    }
}
