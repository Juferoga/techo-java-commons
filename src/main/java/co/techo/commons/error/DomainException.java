package co.techo.commons.error;

import java.net.URI;
import java.util.List;
import java.util.Objects;

public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String title;
    private final String code;
    private final FieldError[] fieldErrors;

    protected DomainException(int status, String title, String code, String detail, List<FieldError> errors) {
        super(Objects.requireNonNull(detail, "El detalle es obligatorio"));
        this.status = status;
        this.title = Objects.requireNonNull(title, "El título es obligatorio");
        this.code = Objects.requireNonNull(code, "El código es obligatorio");
        this.fieldErrors = List.copyOf(errors).toArray(FieldError[]::new);
    }

    public int status() {
        return status;
    }

    public String title() {
        return title;
    }

    public String code() {
        return code;
    }

    public String detail() {
        return getMessage();
    }

    public List<FieldError> errors() {
        return List.of(fieldErrors);
    }

    public ProblemDetails toProblemDetails(URI instance, String requestId) {
        return new ProblemDetails(
                ProblemDetails.BLANK_TYPE, title, status, detail(), instance, code, requestId, errors());
    }
}
