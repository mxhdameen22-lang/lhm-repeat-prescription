package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;

/**
 * A prescription is one of the items of a treatment course. It is composed
 * of one or more prescription lines.
 *
 * OCL BR02 (multiplicity 1..*):
 *   context Prescription
 *   inv atLeastOneLine: self.lines->notEmpty()
 */
public class Prescription extends TreatmentItem {

    private final LocalDate prescribedOn;
    private final String notes;
    private final TreatmentCourse course;
    private final List<PrescriptionLine> lines;   // composition 1 -- 1..*
    private Practitioner authorisedBy;

    public Prescription(String description, TreatmentCourse course, LocalDate prescribedOn,
                        String notes, List<PrescriptionLine> lines) {
        super(description, Money.ZERO);
        Ocl.inv(lines != null && !lines.isEmpty(), "BR02",
                "A prescription must contain at least one line (multiplicity 1..*)");
        if (course == null) {
            throw new IllegalArgumentException("A prescription belongs to a treatment course");
        }
        this.course = course;
        this.prescribedOn = prescribedOn;
        this.notes = notes;
        this.lines = new ArrayList<>(lines);
        course.addItem(this);
    }

    /** Sum of quantity * unit cost over all lines. */
    @Override
    public Money getCost() {
        Money total = Money.ZERO;
        for (PrescriptionLine line : lines) {
            total = total.plus(line.lineCost());
        }
        return total;
    }

    public List<PrescriptionLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public TreatmentCourse getCourse() {
        return course;
    }

    public Patient getPatient() {
        return course.getPatient();
    }

    public LocalDate getPrescribedOn() {
        return prescribedOn;
    }

    public String getNotes() {
        return notes;
    }

    public Practitioner getAuthorisedBy() {
        return authorisedBy;
    }

    void setAuthorisedBy(Practitioner practitioner) {
        this.authorisedBy = practitioner;
    }
}
