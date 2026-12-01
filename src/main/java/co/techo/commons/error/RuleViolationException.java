package co.techo.commons.error;

import java.util.List;

public class RuleViolationException extends DomainException {

    public static final int STATUS = 422;
    public static final String TITLE = "Contenido no procesable";
    public static final String DEFAULT_CODE = "RULE_VIOLATION";

    private static final long serialVersionUID = 1L;

    public RuleViolationException(String detail) {
        this(DEFAULT_CODE, detail);
    }

    public RuleViolationException(String code, String detail) {
        super(STATUS, TITLE, code, detail, List.of());
    }
}
