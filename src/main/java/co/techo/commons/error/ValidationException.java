package co.techo.commons.error;

import java.util.List;

public class ValidationException extends DomainException {

    public static final int STATUS = 400;
    public static final String TITLE = "Solicitud incorrecta";
    public static final String DEFAULT_CODE = "VALIDATION_ERROR";
    public static final String DEFAULT_DETAIL = "La solicitud tiene datos no válidos.";

    private static final long serialVersionUID = 1L;

    public ValidationException(List<FieldError> errors) {
        this(DEFAULT_CODE, DEFAULT_DETAIL, errors);
    }

    public ValidationException(String detail, List<FieldError> errors) {
        this(DEFAULT_CODE, detail, errors);
    }

    public ValidationException(String code, String detail, List<FieldError> errors) {
        super(STATUS, TITLE, code, detail, errors);
    }
}
