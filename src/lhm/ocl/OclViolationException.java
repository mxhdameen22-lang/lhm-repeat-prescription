package lhm.ocl;

/**
 * Thrown when an OCL constraint (invariant, pre-condition or post-condition)
 * is broken at run time. The rule id (e.g. "BR04") links the failure back to
 * the business rules catalogue in the report.
 */
public class OclViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String ruleId;
    private final String kind;

    public OclViolationException(String ruleId, String kind, String message) {
        super("[" + ruleId + " " + kind + "] " + message);
        this.ruleId = ruleId;
        this.kind = kind;
    }

    /** Business rule id, for example "BR04". */
    public String getRuleId() {
        return ruleId;
    }

    /** "inv", "pre" or "post". */
    public String getKind() {
        return kind;
    }
}
