package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A treatment course received by one patient. It is composed of treatment
 * items and involves one or more practitioners. The final cost and the
 * completion date are recorded when the course ends.
 */
public class TreatmentCourse {

    private final String courseId;
    private final Patient patient;
    private final LocalDate startDate;
    private int expectedDuration; // days, may change during the treatment
    private CourseStatus status = CourseStatus.ACTIVE;
    private final List<TreatmentItem> items = new ArrayList<>();          // composition 1 -- 0..*
    private final List<Practitioner> practitioners = new ArrayList<>();   // 0..* -- 1..*
    private Money finalCost;
    private LocalDate completionDate;

    public TreatmentCourse(String courseId, Patient patient, LocalDate startDate,
                           int expectedDuration, Practitioner contactPractitioner) {
        if (patient == null || contactPractitioner == null) {
            throw new IllegalArgumentException("A course needs a patient and a contact practitioner");
        }
        this.courseId = courseId;
        this.patient = patient;
        this.startDate = startDate;
        this.expectedDuration = expectedDuration;
        this.practitioners.add(contactPractitioner);
        patient.addCourse(this);
    }

    public boolean isActive() {
        return status == CourseStatus.ACTIVE;
    }

    public void addItem(TreatmentItem item) {
        items.add(item);
    }

    public void addPractitioner(Practitioner p) {
        if (!practitioners.contains(p)) {
            practitioners.add(p);
        }
    }

    /** Polymorphic total: each item prices itself through getCost(). */
    public Money totalCost() {
        Money total = Money.ZERO;
        for (TreatmentItem item : items) {
            total = total.plus(item.getCost());
        }
        return total;
    }

    /** The duration may be changed during the treatment. */
    public void changeDuration(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Duration must be positive");
        }
        this.expectedDuration = days;
    }

    /** Records the final cost and completion date at the end of treatment. */
    public void complete(LocalDate date) {
        this.status = CourseStatus.COMPLETED;
        this.completionDate = date;
        this.finalCost = totalCost();
    }

    public void cancel() {
        this.status = CourseStatus.CANCELLED;
    }

    public String getCourseId() {
        return courseId;
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public int getExpectedDuration() {
        return expectedDuration;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public List<TreatmentItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Practitioner> getPractitioners() {
        return Collections.unmodifiableList(practitioners);
    }

    public Money getFinalCost() {
        return finalCost;
    }

    public LocalDate getCompletionDate() {
        return completionDate;
    }
}
