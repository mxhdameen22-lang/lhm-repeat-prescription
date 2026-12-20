package lhm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lhm.ocl.Ocl;

/**
 * The central class of the "Issue Repeat Prescription" use case.
 *
 * A repeat prescription knows when its next issue is due, whether it is
 * eligible, and how to suspend, cancel or resume itself. Each time it is
 * issued it creates a PrescriptionIssue (composition 1 -- 0..*), and every
 * status change is kept in its history (composition 1 -- 0..*).
 *
 * Status can only change through suspend(), cancel(), resume() and
 * issueNext() (encapsulation): there is no public setStatus().
 */
public class RepeatPrescription extends Prescription {

    private final String id;
    private final int intervalDays;
    private int repeatsRemaining;
    private LocalDate nextDueDate;
    private PrescriptionStatus status = PrescriptionStatus.ACTIVE;
    private boolean underReview;   // set when referred to the practitioner (flow 4a)
    private final List<PrescriptionIssue> issues = new ArrayList<>();
    private final List<StatusChange> history = new ArrayList<>();

    public RepeatPrescription(String id, TreatmentCourse course, LocalDate prescribedOn, String notes,
                              List<PrescriptionLine> lines, int intervalDays, int repeats,
                              LocalDate firstDueDate, Practitioner authorisedBy) {
        super("Repeat prescription " + id, course, prescribedOn, notes, lines);
        // BR01 inv: intervalDays >= 1 and repeatsRemaining >= 0
        Ocl.inv(intervalDays >= 1, "BR01", "Interval must be at least 1 day (was " + intervalDays + ")");
        Ocl.inv(repeats >= 0, "BR01", "Repeats remaining cannot be negative (was " + repeats + ")");
        // BR03 inv (navigation): repeatsRemaining <= authorisedBy.maxRepeatsAllowed()
        Ocl.pre(authorisedBy != null, "BR03", "A repeat prescription must be authorised by a practitioner");
        Ocl.inv(repeats <= authorisedBy.maxRepeatsAllowed(), "BR03",
                authorisedBy.getRole() + " may authorise at most " + authorisedBy.maxRepeatsAllowed()
                + " repeats (asked for " + repeats + ")");
        this.id = id;
        this.intervalDays = intervalDays;
        this.repeatsRemaining = repeats;
        this.nextDueDate = firstDueDate;
        authorisedBy.authorise(this);
    }

    /** True when the next issue date has been reached. */
    public boolean isDue(LocalDate date) {
        return !nextDueDate.isAfter(date);
    }

    /**
     * Eligibility rule from the use case (step 3): status ACTIVE, treatment
     * course active, repeats remaining and interval elapsed.
     */
    public boolean isEligible(LocalDate date) {
        return status == PrescriptionStatus.ACTIVE
                && !underReview
                && repeatsRemaining > 0
                && getCourse().isActive()
                && isDue(date);
    }

    /**
     * Produces the next issue.
     *
     * OCL BR04:
     *   context RepeatPrescription::issueNext(date : Date) : PrescriptionIssue
     *   pre: self.status = PrescriptionStatus::ACTIVE and self.repeatsRemaining > 0
     *        and self.course.isActive() and self.nextDueDate <= date
     * OCL BR05:
     *   post: self.repeatsRemaining = self.repeatsRemaining@pre - 1
     *     and self.nextDueDate = self.nextDueDate@pre + self.intervalDays
     *     and self.issues->size() = self.issues@pre->size() + 1
     *     and (self.repeatsRemaining = 0 implies self.status = PrescriptionStatus::COMPLETED)
     * OCL BR13:
     *   inv: self.issues->isUnique(i | i.issuedOn)
     */
    public PrescriptionIssue issueNext(LocalDate date) {
        Ocl.pre(isEligible(date), "BR04", "Prescription " + id + " is not eligible on " + date
                + " (status=" + status + ", repeatsRemaining=" + repeatsRemaining
                + ", underReview=" + underReview + ", courseActive=" + getCourse().isActive()
                + ", nextDue=" + nextDueDate + ")");

        Ocl.pre(!hasIssueOn(date), "BR13", "Prescription " + id + " has already been issued on " + date);

        int repeatsPre = repeatsRemaining;            // @pre values
        LocalDate duePre = nextDueDate;
        int issuesPre = issues.size();

        PrescriptionIssue issue = new PrescriptionIssue(id + "-" + (issuesPre + 1), this, date);
        issues.add(issue);
        repeatsRemaining--;
        nextDueDate = duePre.plusDays(intervalDays);
        if (repeatsRemaining == 0) {
            status = PrescriptionStatus.COMPLETED;
        }

        Ocl.post(repeatsRemaining == repeatsPre - 1, "BR05", "repeatsRemaining must drop by one");
        Ocl.post(nextDueDate.equals(duePre.plusDays(intervalDays)), "BR05", "nextDueDate must move on by the interval");
        Ocl.post(issues.size() == issuesPre + 1, "BR05", "exactly one issue must be added");
        Ocl.post(repeatsRemaining != 0 || status == PrescriptionStatus.COMPLETED, "BR05",
                "a prescription with no repeats left must be COMPLETED");
        Ocl.inv(issuedOnDatesAreUnique(), "BR13", "Only one issue may be produced per day");
        return issue;
    }

    /**
     * OCL BR07 / BR08:
     *   context RepeatPrescription::suspend(by : Practitioner, reason : String)
     *   pre: by <> null and reason.size() > 0
     *   pre: self.status = PrescriptionStatus::ACTIVE
     *   post: self.status = PrescriptionStatus::SUSPENDED
     *     and self.history->size() = self.history@pre->size() + 1
     *     and self.history->last().changedBy = by
     */
    public void suspend(Practitioner by, String reason, LocalDateTime when) {
        checkWhoAndWhy(by, reason);
        Ocl.pre(status == PrescriptionStatus.ACTIVE, "BR08",
                "Only an ACTIVE prescription can be suspended (status is " + status + ")");
        changeStatus(PrescriptionStatus.SUSPENDED, reason, by, when);
    }

    /**
     * OCL BR07 / BR08:
     *   context RepeatPrescription::cancel(by : Practitioner, reason : String)
     *   pre: by <> null and reason.size() > 0
     *   pre: self.status = PrescriptionStatus::ACTIVE or self.status = PrescriptionStatus::SUSPENDED
     *   post: self.status = PrescriptionStatus::CANCELLED
     */
    public void cancel(Practitioner by, String reason, LocalDateTime when) {
        checkWhoAndWhy(by, reason);
        Ocl.pre(status == PrescriptionStatus.ACTIVE || status == PrescriptionStatus.SUSPENDED, "BR08",
                "Only an ACTIVE or SUSPENDED prescription can be cancelled (status is " + status + ")");
        changeStatus(PrescriptionStatus.CANCELLED, reason, by, when);
    }

    /**
     * OCL BR08 (cancelled is final):
     *   context RepeatPrescription::resume(by : Practitioner)
     *   pre: by <> null and self.status = PrescriptionStatus::SUSPENDED
     *   post: self.status = PrescriptionStatus::ACTIVE
     */
    public void resume(Practitioner by, LocalDateTime when) {
        Ocl.pre(by != null, "BR07", "Only a practitioner can resume a prescription");
        Ocl.pre(status == PrescriptionStatus.SUSPENDED, "BR08",
                "Only a SUSPENDED prescription can be resumed (status is " + status + ")");
        changeStatus(PrescriptionStatus.ACTIVE, "Resumed", by, when);
    }

    /** Flow 4a: hold the prescription until a practitioner has reviewed it. */
    public void referForReview() {
        this.underReview = true;
    }

    /**
     * The practitioner has reviewed the prescription and allows the cycle to
     * consider it again.
     *   pre: by <> null and self.underReview = true
     */
    public void clearReview(Practitioner by) {
        Ocl.pre(by != null, "BR07", "Only a practitioner can clear a review");
        Ocl.pre(underReview, "BR08", "Prescription " + id + " is not under review");
        this.underReview = false;
    }

    public boolean isUnderReview() {
        return underReview;
    }

    private void checkWhoAndWhy(Practitioner by, String reason) {
        Ocl.pre(by != null, "BR07", "Only a practitioner can change a prescription");
        Ocl.pre(reason != null && !reason.isBlank(), "BR07", "A reason must be recorded");
    }

    private void changeStatus(PrescriptionStatus newStatus, String reason, Practitioner by, LocalDateTime when) {
        int historyPre = history.size();
        status = newStatus;
        history.add(new StatusChange(when, newStatus, reason, by));
        Ocl.post(status == newStatus, "BR07", "status must be " + newStatus);
        Ocl.post(history.size() == historyPre + 1, "BR07", "one history entry must be added");
        Ocl.post(history.get(history.size() - 1).getChangedBy() == by, "BR07", "history must record who changed it");
    }

    private boolean hasIssueOn(LocalDate date) {
        for (PrescriptionIssue i : issues) {
            if (i.getIssuedOn().equals(date)) {
                return true;
            }
        }
        return false;
    }

    private boolean issuedOnDatesAreUnique() {
        Set<LocalDate> seen = new HashSet<>();
        for (PrescriptionIssue i : issues) {
            if (!seen.add(i.getIssuedOn())) {
                return false;
            }
        }
        return true;
    }

    public String getId() {
        return id;
    }

    public int getIntervalDays() {
        return intervalDays;
    }

    public int getRepeatsRemaining() {
        return repeatsRemaining;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public List<PrescriptionIssue> getIssues() {
        return Collections.unmodifiableList(issues);
    }

    public List<StatusChange> getHistory() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return id + " [" + status + (underReview ? ", UNDER REVIEW" : "") + ", repeats left " + repeatsRemaining + ", next due " + nextDueDate + "] for "
                + getPatient().getName();
    }
}
