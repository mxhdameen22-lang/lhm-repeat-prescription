package lhm.model;

/** A check-up is charged at its fee. */
public class CheckUp extends TreatmentItem {

    public CheckUp(String description, Money fee) {
        super(description, fee);
    }

    @Override
    public Money getCost() {
        return getFee();
    }
}
