package lhm.model;

/** An external insurer that issues policies and confirms cover. */
public class Insurer {

    private final String name;

    public Insurer(String name) {
        this.name = name;
    }

    /**
     * The insurer confirms cover when the policy is one of its own and the
     * claim is within the policy's limit per claim.
     */
    public boolean confirmCover(InsurancePolicy policy, Money cost) {
        return policy != null
                && policy.getInsurer() == this
                && !cost.isGreaterThan(policy.getClaimLimit());
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
