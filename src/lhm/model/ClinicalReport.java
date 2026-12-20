package lhm.model;

/**
 * A clinical report attached to a course. If the report recorded an adverse
 * reaction to an active ingredient, the previous-history safety check uses it.
 */
public class ClinicalReport extends TreatmentItem {

    private final String adverseReactionTo; // may be null

    public ClinicalReport(String description, Money fee, String adverseReactionTo) {
        super(description, fee);
        this.adverseReactionTo = adverseReactionTo;
    }

    public String getAdverseReactionTo() {
        return adverseReactionTo;
    }

    public boolean recordsReactionTo(String activeIngredient) {
        return adverseReactionTo != null && activeIngredient != null
                && adverseReactionTo.equalsIgnoreCase(activeIngredient.trim());
    }

    @Override
    public Money getCost() {
        return getFee();
    }
}
