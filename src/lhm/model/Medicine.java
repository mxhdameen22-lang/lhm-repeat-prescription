package lhm.model;

/** A medicine. Its cost is the price of one unit (one tablet, one vial...). */
public class Medicine extends TreatmentItem {

    private final String name;
    private final MedicineForm form;
    private final String activeIngredient;
    private final Money unitCost;

    public Medicine(String name, MedicineForm form, String activeIngredient, Money unitCost) {
        super(name + " (" + form + ")", Money.ZERO);
        if (unitCost == null || unitCost.isNegative()) {
            throw new IllegalArgumentException("Unit cost must be zero or more");
        }
        this.name = name;
        this.form = form;
        this.activeIngredient = activeIngredient;
        this.unitCost = unitCost;
    }

    @Override
    public Money getCost() {
        return unitCost;
    }

    public String getName() {
        return name;
    }

    public MedicineForm getForm() {
        return form;
    }

    public String getActiveIngredient() {
        return activeIngredient;
    }

    public Money getUnitCost() {
        return unitCost;
    }
}
