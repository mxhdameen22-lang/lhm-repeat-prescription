package lhm.model;

/**
 * Abstract treatment item. The case study lists the things a treatment
 * course can contain: operations, vaccinations, consultations, check-ups,
 * medicine, clinical reports and prescriptions. Each one works out its own
 * cost, so a course can total its items without knowing their types.
 */
public abstract class TreatmentItem {

    private final String description;
    private final Money fee;

    protected TreatmentItem(String description, Money fee) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A treatment item needs a description");
        }
        if (fee == null || fee.isNegative()) {
            throw new IllegalArgumentException("Fee must be zero or more");
        }
        this.description = description;
        this.fee = fee;
    }

    /** Polymorphic: each kind of item prices itself. */
    public abstract Money getCost();

    public String getDescription() {
        return description;
    }

    public Money getFee() {
        return fee;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + ": " + description + " = " + getCost();
    }
}
