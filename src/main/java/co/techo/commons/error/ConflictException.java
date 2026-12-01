package co.techo.commons.error;

import java.util.List;

public class ConflictException extends DomainException {

    public static final int STATUS = 409;
    public static final String TITLE = "Conflicto";
    public static final String DEFAULT_CODE = "CONFLICT";

    private static final long serialVersionUID = 1L;

    public ConflictException(String detail) {
        this(DEFAULT_CODE, detail);
    }

    public ConflictException(String code, String detail) {
        super(STATUS, TITLE, code, detail, List.of());
    }
}
