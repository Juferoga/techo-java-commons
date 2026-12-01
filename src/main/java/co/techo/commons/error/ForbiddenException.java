package co.techo.commons.error;

import java.util.List;

public class ForbiddenException extends DomainException {

    public static final int STATUS = 403;
    public static final String TITLE = "Prohibido";
    public static final String DEFAULT_CODE = "FORBIDDEN";

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String detail) {
        this(DEFAULT_CODE, detail);
    }

    public ForbiddenException(String code, String detail) {
        super(STATUS, TITLE, code, detail, List.of());
    }
}
