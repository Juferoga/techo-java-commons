package co.techo.commons.error;

import java.util.List;

public class NotFoundException extends DomainException {

    public static final int STATUS = 404;
    public static final String TITLE = "No encontrado";
    public static final String DEFAULT_CODE = "NOT_FOUND";

    private static final long serialVersionUID = 1L;

    public NotFoundException(String detail) {
        this(DEFAULT_CODE, detail);
    }

    public NotFoundException(String code, String detail) {
        super(STATUS, TITLE, code, detail, List.of());
    }
}
