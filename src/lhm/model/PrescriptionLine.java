package lhm.model;

import lhm.ocl.Ocl;

/**
 * One line of a prescription: a medicine with its dosage and quantity.
 *
 * OCL BR09:
 *   context PrescriptionLine
 *   inv validLine: self.quantity > 0 and self.medicine->size() = 1
 */
public class PrescriptionLine {

    private final Medicine medicine;   // multiplicity 1
    private final String dosage;
    private final int quantity;

    public PrescriptionLine(Medicine medicine, String dosage, int quantity) {
        Ocl.inv(medicine != null, "BR09", "A prescription line must refer to exactly one medicine");
        Ocl.inv(quantity > 0, "BR09", "Quantity must be greater than 0 (was " + quantity + ")");
        this.medicine = medicine;
        this.dosage = dosage;
        this.quantity = quantity;
    }

    /** quantity * medicine.unitCost */
    public Money lineCost() {
        return medicine.getUnitCost().times(quantity);
    }

    public Medicine getMedicine() {
        return medicine;
    }

    public String getDosage() {
        return dosage;
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public String toString() {
        return quantity + " x " + medicine.getName() + " (" + dosage + ")";
    }
}
