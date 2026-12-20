package lhm.system;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lhm.events.AuditLog;
import lhm.events.EventType;
import lhm.events.NotificationService;
import lhm.events.PrescriptionEvent;
import lhm.events.PrescriptionEventListener;
import lhm.model.InsurancePolicy;
import lhm.model.Money;
import lhm.model.Notification;
import lhm.model.Patient;
import lhm.model.Practitioner;
import lhm.model.PrescriptionIssue;
import lhm.model.PrescriptionLine;
import lhm.model.PrescriptionStatus;
import lhm.model.RepeatPrescription;
import lhm.model.Surgery;
import lhm.ocl.Ocl;
import lhm.payment.PaymentGateway;
import lhm.payment.RepeatPrescriptionPayment;

/**
 * &lt;&lt;system&gt;&gt; class and single entry point (Facade) for the
 * "Issue Repeat Prescription" use case. The Scheduler, surgery terminals and
 * practitioner screens call only these public methods.
 *
 * LHMSystem is also the Subject of the Observer pattern: it publishes
 * PrescriptionEvents to every registered PrescriptionEventListener.
 */
public class LHMSystem {

    /** Time of day the scheduler runs the daily repeat cycle. */
    public static final LocalTime CYCLE_TIME = LocalTime.of(6, 0);

    private final Map<String, Patient> patients = new LinkedHashMap<>();
    private final Map<String, Practitioner> practitioners = new LinkedHashMap<>();
    private final Map<String, Surgery> surgeries = new LinkedHashMap<>();
    private final Map<String, RepeatPrescription> prescriptions = new LinkedHashMap<>();
    private final Map<String, PrescriptionIssue> issues = new LinkedHashMap<>();

    private final List<PrescriptionEventListener> listeners = new ArrayList<>();
    private final SafetyChecker safetyChecker = new SafetyChecker();
    private final NotificationService notificationService = new NotificationService();
    private final AuditLog auditLog = new AuditLog();

    public LHMSystem() {
        addListener(notificationService);
        addListener(auditLog);
    }

    // ------------------------------------------------------------------ Observer (Subject side)

    public void addListener(PrescriptionEventListener listener) {
        listeners.add(listener);
    }

    public void removeListener(PrescriptionEventListener listener) {
        listeners.remove(listener);
    }

    private void publish(EventType type, RepeatPrescription rp, PrescriptionIssue issue,
                         String detail, LocalDateTime time) {
        PrescriptionEvent event = new PrescriptionEvent(type, rp, issue, detail, time);
        for (PrescriptionEventListener l : listeners) {
            l.onEvent(event);   // polymorphic call - the subject does not know the concrete observer
        }
    }

    // ------------------------------------------------------------------ registration (seed data)

    public void registerPatient(Patient p) {
        patients.put(p.getId(), p);
    }

    public void registerPractitioner(Practitioner p) {
        practitioners.put(p.getId(), p);
    }

    public void registerSurgery(Surgery s) {
        surgeries.put(s.getId(), s);
    }

    public void addRepeatPrescription(RepeatPrescription rp) {
        Ocl.pre(!prescriptions.containsKey(rp.getId()), "BR01", "Duplicate prescription id " + rp.getId());
        prescriptions.put(rp.getId(), rp);
    }

    // ------------------------------------------------------------------ use case: Issue Repeat Prescription

    /**
     * Step 1-7 of the main success scenario. Runs the daily repeat cycle and
     * returns the number of issues produced. Running it twice on the same
     * day produces nothing the second time (idempotent, risk R2).
     */
    public int runRepeatCycle(LocalDate date) {
        LocalDateTime now = date.atTime(CYCLE_TIME);
        int produced = 0;
        for (RepeatPrescription rp : findDuePrescriptions(date)) {
            if (!checkEligibility(rp.getId(), date)) {                       // 3a
                publish(EventType.SKIPPED, rp, null, "not eligible (status " + rp.getStatus()
                        + ", course active " + rp.getCourse().isActive() + ")", now);
                continue;
            }
            List<String> conflicts = checkAllergies(rp.getId(), date);
            if (!conflicts.isEmpty()) {                                       // 4a
                referToPractitioner(rp.getId(), String.join("; ", conflicts), now);
                continue;
            }
            issueRepeatPrescription(rp.getId(), date);                        // 5-7
            produced++;
        }
        return produced;
    }

    /**
     * Step 2: repeat prescriptions (not cancelled or completed) whose due date
     * has been reached. Prescriptions waiting for a practitioner's review are
     * left out so the practitioner is not asked again every day.
     */
    public List<RepeatPrescription> findDuePrescriptions(LocalDate date) {
        List<RepeatPrescription> due = new ArrayList<>();
        for (RepeatPrescription rp : prescriptions.values()) {
            boolean open = rp.getStatus() == PrescriptionStatus.ACTIVE
                    || rp.getStatus() == PrescriptionStatus.SUSPENDED;
            if (open && !rp.isUnderReview() && rp.isDue(date)) {
                due.add(rp);
            }
        }
        return due;
    }

    /** Step 3 (include Check Eligibility). */
    public boolean checkEligibility(String prescriptionId, LocalDate date) {
        return find(prescriptionId).isEligible(date);
    }

    /** Step 4 (include Check Allergies and Previous History). */
    public List<String> checkAllergies(String prescriptionId, LocalDate date) {
        return safetyChecker.findConflicts(find(prescriptionId), date);
    }

    /**
     * Steps 5-7: generate the issue, calculate the charge, apply insurance
     * and notify the patient (through the observers).
     */
    public PrescriptionIssue issueRepeatPrescription(String prescriptionId, LocalDate date) {
        RepeatPrescription rp = find(prescriptionId);
        Ocl.pre(checkAllergies(prescriptionId, date).isEmpty(), "BR06",
                "Allergy or history conflict - prescription " + prescriptionId + " must be reviewed, not issued");

        PrescriptionIssue issue = rp.issueNext(date);       // BR04 pre / BR05 post inside
        issues.put(issue.getIssueId(), issue);
        calculateCharge(issue.getIssueId());
        applyInsurance(issue.getIssueId(), date);
        publish(EventType.ISSUED, rp, issue, null, date.atTime(CYCLE_TIME));
        return issue;
    }

    /**
     * Step 6 (include Calculate Charge).
     *
     * OCL BR10:
     *   context LHMSystem::calculateCharge(issue : PrescriptionIssue) : Money
     *   post: result = issue.prescription.lines->collect(l | l.medicine.unitCost * l.quantity)->sum()
     *     and result >= 0
     */
    public Money calculateCharge(String issueId) {
        PrescriptionIssue issue = findIssue(issueId);
        Money total = Money.ZERO;
        for (PrescriptionLine line : issue.getPrescription().getLines()) {
            total = total.plus(line.getMedicine().getUnitCost().times(line.getQuantity()));
        }
        issue.setCharge(total);
        Ocl.post(total.equals(issue.getPrescription().getCost()) && !total.isNegative(), "BR10",
                "Charge must equal the sum of the line costs");
        return total;
    }

    /**
     * Step 6a/6b (extend Apply Insurance Cover and Surcharge). Returns the
     * patient's share. If the insurer refuses cover the patient pays in full.
     *
     * OCL BR11:
     *   post: result >= 0 and result = issue.charge - issue.cover + surcharge
     */
    public Money applyInsurance(String issueId, LocalDate date) {
        PrescriptionIssue issue = findIssue(issueId);
        Money charge = issue.getCharge();
        Optional<InsurancePolicy> policy = issue.getPatient().getValidPolicy(date);
        if (policy.isEmpty()) {
            issue.setPricing(charge, Money.ZERO, charge, null);
            return charge;
        }
        Money cover = policy.get().calculateCover(issue);
        if (cover.isZero()) {                                   // 6b insurer refused
            issue.setPricing(charge, Money.ZERO, charge, null);
            return charge;
        }
        Money surcharge = policy.get().calculateSurcharge(issue);
        Money share = charge.minus(cover).plus(surcharge);
        Ocl.post(!share.isNegative(), "BR11", "Patient share cannot be negative");
        issue.setPricing(charge, cover, share, policy.get());
        return share;
    }

    /** Extend "Notify Patient": a direct message to the patient of an issue. */
    public void notifyPatient(String issueId, String message) {
        PrescriptionIssue issue = findIssue(issueId);
        Patient patient = issue.getPatient();
        if (patient.isNotificationsEnabled()) {
            new Notification(message, issue.getIssuedOn().atTime(CYCLE_TIME), List.of(patient)).send();
        }
    }

    /** Extend "Refer to Practitioner Review" (alternative flow 4a). */
    public void referToPractitioner(String prescriptionId, String reason, LocalDateTime when) {
        RepeatPrescription rp = find(prescriptionId);
        rp.referForReview();
        publish(EventType.REFERRED, rp, null, reason, when);
    }

    /** The practitioner has reviewed a referred prescription. */
    public void clearReview(String prescriptionId, String practitionerId, LocalDateTime when) {
        RepeatPrescription rp = find(prescriptionId);
        rp.clearReview(findPractitioner(practitionerId));
        publish(EventType.REVIEWED, rp, null, null, when);
    }

    // ------------------------------------------------------------------ Stop Prescription (practitioner)

    public void suspendPrescription(String prescriptionId, String practitionerId, String reason, LocalDateTime when) {
        RepeatPrescription rp = find(prescriptionId);
        rp.suspend(findPractitioner(practitionerId), reason, when);
        publish(EventType.SUSPENDED, rp, null, reason, when);
    }

    public void cancelPrescription(String prescriptionId, String practitionerId, String reason, LocalDateTime when) {
        RepeatPrescription rp = find(prescriptionId);
        rp.cancel(findPractitioner(practitionerId), reason, when);
        publish(EventType.CANCELLED, rp, null, reason, when);
    }

    public void resumePrescription(String prescriptionId, String practitionerId, LocalDateTime when) {
        RepeatPrescription rp = find(prescriptionId);
        rp.resume(findPractitioner(practitionerId), when);
        publish(EventType.RESUMED, rp, null, null, when);
    }

    // ------------------------------------------------------------------ Collect Prescription at Any Surgery

    /**
     * Step 8: surgery staff check ID, take payment through the chosen gateway
     * (Bridge) and record the collection. If the payment fails the issue
     * stays READY (alternative flow 8b) and false is returned.
     */
    public boolean recordCollection(String issueId, String surgeryId, boolean idChecked,
                                    PaymentGateway gateway, LocalDateTime when) {
        PrescriptionIssue issue = findIssue(issueId);
        Surgery surgery = surgeries.get(surgeryId);
        Ocl.pre(surgery != null, "BR12", "Unknown surgery " + surgeryId);
        Ocl.pre(idChecked, "BR12", "Patient ID must be checked before collection");

        if (issue.getPatientShare().isGreaterThan(Money.ZERO)) {
            RepeatPrescriptionPayment payment = new RepeatPrescriptionPayment(issue, gateway);
            if (!payment.pay()) {
                publish(EventType.PAYMENT_FAILED, issue.getPrescription(), issue,
                        "declined by " + gateway.getName(), when);
                return false;
            }
            issue.attachPayment(payment);
        }
        issue.markCollected(surgery, idChecked, when);
        publish(EventType.COLLECTED, issue.getPrescription(), issue, "at " + surgery.getName(), when);
        return true;
    }

    /** A patient's ACTIVE repeat prescriptions. */
    public List<RepeatPrescription> listActivePrescriptions(String patientId) {
        List<RepeatPrescription> result = new ArrayList<>();
        for (RepeatPrescription rp : prescriptions.values()) {
            if (rp.getPatient().getId().equals(patientId) && rp.getStatus() == PrescriptionStatus.ACTIVE) {
                result.add(rp);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ lookups

    public RepeatPrescription find(String prescriptionId) {
        RepeatPrescription rp = prescriptions.get(prescriptionId);
        if (rp == null) {
            throw new IllegalArgumentException("No repeat prescription " + prescriptionId);
        }
        return rp;
    }

    public PrescriptionIssue findIssue(String issueId) {
        PrescriptionIssue issue = issues.get(issueId);
        if (issue == null) {
            throw new IllegalArgumentException("No prescription issue " + issueId);
        }
        return issue;
    }

    private Practitioner findPractitioner(String practitionerId) {
        Practitioner p = practitioners.get(practitionerId);
        Ocl.pre(p != null, "BR07", "Only a registered practitioner can change a prescription (" + practitionerId + ")");
        return p;
    }

    public Patient getPatient(String id) {
        return patients.get(id);
    }

    public Practitioner getPractitioner(String id) {
        return practitioners.get(id);
    }

    public Surgery getSurgery(String id) {
        return surgeries.get(id);
    }

    public List<RepeatPrescription> getAllPrescriptions() {
        return Collections.unmodifiableList(new ArrayList<>(prescriptions.values()));
    }

    public NotificationService getNotificationService() {
        return notificationService;
    }

    public AuditLog getAuditLog() {
        return auditLog;
    }
}
