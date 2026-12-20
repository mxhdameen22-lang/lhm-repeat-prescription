package lhm.ocl;

/**
 * Small helper that turns OCL constraints into executable checks.
 *
 * Each method takes the boolean value of the OCL expression, the business
 * rule id and a readable message. If the expression is false an
 * {@link OclViolationException} is thrown, so a broken rule can never pass
 * silently.
 */
public final class Ocl {

    private Ocl() {
        // utility class, no instances
    }

    /** context X inv: expression */
    public static void inv(boolean expression, String ruleId, String message) {
        if (!expression) {
            throw new OclViolationException(ruleId, "inv", message);
        }
    }

    /** context X::op() pre: expression */
    public static void pre(boolean expression, String ruleId, String message) {
        if (!expression) {
            throw new OclViolationException(ruleId, "pre", message);
        }
    }

    /** context X::op() post: expression */
    public static void post(boolean expression, String ruleId, String message) {
        if (!expression) {
            throw new OclViolationException(ruleId, "post", message);
        }
    }
}
