package lhm.model;

/** A recorded allergy of a patient, used by the allergy safety check. */
public class Allergy {

    private final String substance;
    private final String severity;

    public Allergy(String substance, String severity) {
        if (substance == null || substance.isBlank()) {
            throw new IllegalArgumentException("Allergy substance is required");
        }
        this.substance = substance;
        this.severity = severity;
    }

    /** True if the given active ingredient is this allergy's substance. */
    public boolean matches(String activeIngredient) {
        return activeIngredient != null && substance.equalsIgnoreCase(activeIngredient.trim());
    }

    public String getSubstance() {
        return substance;
    }

    public String getSeverity() {
        return severity;
    }

    @Override
    public String toString() {
        return substance + " (" + severity + ")";
    }
}
