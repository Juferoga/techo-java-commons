package co.techo.commons.error;

import java.util.List;

public class UnauthenticatedException extends DomainException {

    public static final int STATUS = 401;
    public static final String TITLE = "No autorizado";
    public static final String DEFAULT_CODE = "UNAUTHENTICATED";

    private static final long serialVersionUID = 1L;

    public UnauthenticatedException(String detail) {
        this(DEFAULT_CODE, detail);
    }

    public UnauthenticatedException(String code, String detail) {
        super(STATUS, TITLE, code, detail, List.of());
    }
}
