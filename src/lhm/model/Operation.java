package lhm.model;

/** An operation: surgeon fee plus a theatre charge. */
public class Operation extends TreatmentItem {

    private final Money theatreCharge;

    public Operation(String description, Money fee, Money theatreCharge) {
        super(description, fee);
        this.theatreCharge = theatreCharge;
    }

    @Override
    public Money getCost() {
        return getFee().plus(theatreCharge);
    }
}
