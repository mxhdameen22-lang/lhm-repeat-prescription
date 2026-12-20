package lhm.model;

/** A consultation is charged at its fee. */
public class Consultation extends TreatmentItem {

    public Consultation(String description, Money fee) {
        super(description, fee);
    }

    @Override
    public Money getCost() {
        return getFee();
    }
}
