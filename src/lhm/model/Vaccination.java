package lhm.model;

/** A vaccination: administration fee plus the cost of the dose. */
public class Vaccination extends TreatmentItem {

    private final Money doseCost;

    public Vaccination(String description, Money fee, Money doseCost) {
        super(description, fee);
        this.doseCost = doseCost;
    }

    @Override
    public Money getCost() {
        return getFee().plus(doseCost);
    }
}
