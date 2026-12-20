package lhm.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lhm.ocl.Ocl;
import lhm.payment.Payment;

/**
 * One issue of a repeat prescription: the batch of medicine the patient
 * collects. It can be collected at any one surgery (0..1), is paid by at
 * most one payment (0..1) and may be covered by one insurance policy (0..1).
 */
public class PrescriptionIssue {

    private final String issueId;
    private final RepeatPrescription prescription;
    private final LocalDate issuedOn;
    private IssueStatus status = IssueStatus.READY;
    private Money charge = Money.ZERO;
    private Money cover = Money.ZERO;
    private Money patientShare = Money.ZERO;
    private InsurancePolicy policy;      // 0..1
    private Surgery collectedAt;         // 0..1
    private LocalDateTime collectedOn;
    private Payment payment;             // 0..1

    /** Created only by RepeatPrescription.issueNext() (composition). */
    PrescriptionIssue(String issueId, RepeatPrescription prescription, LocalDate issuedOn) {
        this.issueId = issueId;
        this.prescription = prescription;
        this.issuedOn = issuedOn;
    }

    /**
     * OCL BR12:
     *   context PrescriptionIssue::markCollected(surgery : Surgery, idChecked : Boolean)
     *   pre: self.status = IssueStatus::READY and surgery <> null and idChecked = true
     *   post: self.status = IssueStatus::COLLECTED and self.collectedAt = surgery
     */
    public void markCollected(Surgery surgery, boolean idChecked, LocalDateTime when) {
        Ocl.pre(status == IssueStatus.READY, "BR12", "Issue " + issueId + " is " + status + ", not READY");
        Ocl.pre(surgery != null, "BR12", "Collection must be recorded at a surgery");
        Ocl.pre(idChecked, "BR12", "Patient ID must be checked before collection");
        this.status = IssueStatus.COLLECTED;
        this.collectedAt = surgery;
        this.collectedOn = when;
        Ocl.post(status == IssueStatus.COLLECTED && collectedAt == surgery, "BR12",
                "Issue must be COLLECTED at the given surgery");
    }

    /** Alternative flow 8a: not collected before it expires. */
    public void expire() {
        Ocl.pre(status == IssueStatus.READY, "BR12", "Only a READY issue can expire");
        this.status = IssueStatus.EXPIRED;
    }

    /** Stores the result of the charge and insurance calculation. */
    public void setPricing(Money charge, Money cover, Money patientShare, InsurancePolicy policy) {
        this.charge = charge;
        this.cover = cover;
        this.patientShare = patientShare;
        this.policy = policy;
    }

    public void setCharge(Money charge) {
        this.charge = charge;
        this.patientShare = charge;
    }

    public void attachPayment(Payment payment) {
        this.payment = payment;
    }

    public Patient getPatient() {
        return prescription.getPatient();
    }

    public String getIssueId() {
        return issueId;
    }

    public RepeatPrescription getPrescription() {
        return prescription;
    }

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public IssueStatus getStatus() {
        return status;
    }

    public Money getCharge() {
        return charge;
    }

    public Money getCover() {
        return cover;
    }

    public Money getPatientShare() {
        return patientShare;
    }

    public InsurancePolicy getPolicy() {
        return policy;
    }

    public Surgery getCollectedAt() {
        return collectedAt;
    }

    public LocalDateTime getCollectedOn() {
        return collectedOn;
    }

    public Payment getPayment() {
        return payment;
    }

    @Override
    public String toString() {
        return issueId + " [" + status + "] charge " + charge + ", patient pays " + patientShare;
    }
}
