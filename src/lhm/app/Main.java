package lhm.app;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lhm.model.Money;
import lhm.model.Notification;
import lhm.model.Operation;
import lhm.model.Patient;
import lhm.model.PrescriptionIssue;
import lhm.model.PrescriptionLine;
import lhm.model.RepeatPrescription;
import lhm.model.TreatmentCourse;
import lhm.model.TreatmentItem;
import lhm.model.Vaccination;
import lhm.ocl.OclViolationException;
import lhm.payment.CardGateway;
import lhm.payment.CashDesk;
import lhm.payment.InsurerDirectBilling;
import lhm.payment.Payment;
import lhm.payment.PaymentGateway;
import lhm.payment.RestartFeePayment;
import lhm.payment.TreatmentFeePayment;
import lhm.system.LHMSystem;

/**
 * Console demonstration of the "Issue Repeat Prescription" use case.
 * Run with NetBeans: right-click the project -> Run (or right-click Main.java -> Run File).
 */
public class Main {

    public static void main(String[] args) {
        LHMSystem lhm = SeedData.build();
        LocalDate day1 = SeedData.CYCLE_DATE;

        heading("1. Seed data: repeat prescriptions before the cycle");
        for (RepeatPrescription rp : lhm.getAllPrescriptions()) {
            System.out.println("  " + rp);
        }

        heading("2. Scheduler runs the repeat cycle on " + day1);
        System.out.println("  Due prescriptions found: " + lhm.findDuePrescriptions(day1).size());
        int produced = lhm.runRepeatCycle(day1);
        System.out.println("  Issues produced: " + produced);
        for (String line : lhm.getAuditLog().getEntries()) {
            System.out.println("  AUDIT " + line);
        }

        heading("3. Charge and insurance (include Calculate Charge, extend Apply Insurance)");
        for (String id : List.of("RP-1001-1", "RP-1002-1")) {
            PrescriptionIssue i = lhm.findIssue(id);
            System.out.println("  " + id + " for " + i.getPatient().getName());
            for (PrescriptionLine l : i.getPrescription().getLines()) {
                System.out.println("     " + l + " @ " + l.getMedicine().getUnitCost() + " = " + l.lineCost());
            }
            System.out.println("     charge " + i.getCharge() + " | insurer covers " + i.getCover()
                    + " | patient pays " + i.getPatientShare()
                    + (i.getPolicy() != null ? " (policy " + i.getPolicy().getPolicyNo() + ", cover "
                    + (int) (i.getPolicy().getCoverRate() * 100) + "%, surcharge "
                    + (int) (i.getPolicy().getSurcharge() * 100) + "%)" : " (no insurance)"));
        }

        heading("4. Notifications (Observer pattern)");
        for (Notification n : lhm.getNotificationService().getSent()) {
            System.out.println("  to " + n.getRecipients().get(0).getName() + ": " + n.getMessage());
        }
        System.out.println("  Omar Ali inbox size (notifications disabled): "
                + lhm.getPatient("P2").getInbox().size());

        heading("5. Idempotent cycle: running again on the same day");
        System.out.println("  Issues produced on second run: " + lhm.runRepeatCycle(day1));
        System.out.println("  RP-1001 issues so far: " + lhm.find("RP-1001").getIssues().size());

        heading("6. Collection at any surgery (Bridge: payment through different gateways)");
        CardGateway aishaCard = new CardGateway("4417", Money.of("500.00"));
        boolean ok = lhm.recordCollection("RP-1001-1", "S2", true, aishaCard, day1.atTime(15, 30));
        System.out.println("  Aisha collects RP-1001-1 at Canary Wharf, card: " + ok
                + " -> " + lhm.findIssue("RP-1001-1"));
        CardGateway omarCard = new CardGateway("0042", Money.of("20.00"));
        ok = lhm.recordCollection("RP-1002-1", "S1", true, omarCard, day1.atTime(16, 0));
        System.out.println("  Omar pays by card with GBP 20.00 credit: " + ok
                + " -> issue still " + lhm.findIssue("RP-1002-1").getStatus() + " (flow 8b)");
        CashDesk harleyCash = new CashDesk("Harley Street Surgery");
        ok = lhm.recordCollection("RP-1002-1", "S1", true, harleyCash, day1.atTime(16, 5));
        System.out.println("  Omar pays cash instead: " + ok + " -> " + lhm.findIssue("RP-1002-1"));
        System.out.println("  Payment recorded: " + lhm.findIssue("RP-1002-1").getPayment());

        heading("7. Practitioner suspends, resumes and cancels (Stop Prescription)");
        LocalDateTime t = LocalDateTime.of(2026, 12, 2, 9, 0);
        lhm.resumePrescription("RP-1005", "PR1", t);
        System.out.println("  Grace's RP-1005 resumed: " + lhm.find("RP-1005"));
        System.out.println("  Cycle on 2 Dec produced: " + lhm.runRepeatCycle(LocalDate.of(2026, 12, 2)));
        lhm.cancelPrescription("RP-1001", "PR1", "Medication changed after review", t.plusHours(2));
        System.out.println("  Aisha's RP-1001 cancelled: " + lhm.find("RP-1001"));
        System.out.println("  History: " + lhm.find("RP-1001").getHistory());
        try {
            lhm.resumePrescription("RP-1001", "PR1", t.plusHours(3));
        } catch (OclViolationException e) {
            System.out.println("  Try to resume a cancelled prescription -> " + e.getMessage());
        }
        int dec29 = lhm.runRepeatCycle(LocalDate.of(2026, 12, 29));
        System.out.println("  Cycle on 29 Dec (RP-1001 would have been due): " + dec29
                + " issue(s) in total, RP-1001 issues still " + lhm.find("RP-1001").getIssues().size()
                + ", RP-1007 (Mei, due 20 Dec) issues " + lhm.find("RP-1007").getIssues().size());
        System.out.println("  Lucy's RP-1003 waits for review: " + lhm.find("RP-1003"));

        heading("8. OCL constraints rejecting bad input");
        tryOcl("Line with quantity 0", () -> new PrescriptionLine(SeedData.METFORMIN, "none", 0));
        tryOcl("Prescription with no lines", () -> new RepeatPrescription("RP-X", lhm.find("RP-1007").getCourse(),
                LocalDate.of(2026, 12, 1), "x", List.of(), 28, 2, LocalDate.of(2026, 12, 1), lhm.getPractitioner("PR1")));
        tryOcl("Surgeon authorising 10 repeats", () -> new RepeatPrescription("RP-Y", lhm.find("RP-1004").getCourse(),
                LocalDate.of(2026, 12, 1), "x", List.of(new PrescriptionLine(SeedData.IBUPROFEN, "x", 10)),
                14, 10, LocalDate.of(2026, 12, 1), lhm.getPractitioner("PR2")));
        tryOcl("Issue RP-1007 before it is due", () -> lhm.issueRepeatPrescription("RP-1007", day1));
        tryOcl("Issue RP-1003 despite allergy", () -> lhm.issueRepeatPrescription("RP-1003", day1));
        tryOcl("Suspend without a reason", () -> lhm.suspendPrescription("RP-1007", "PR1", " ", t));
        tryOcl("Collect without ID check", () -> lhm.recordCollection("RP-1005-1", "S3", false, harleyCash, t));

        heading("9. Polymorphism: a course totals mixed treatment items");
        Patient mei = lhm.getPatient("P7");
        TreatmentCourse course = lhm.find("RP-1007").getCourse();
        course.addItem(new Operation("Thyroid nodule biopsy", Money.of("450.00"), Money.of("300.00")));
        course.addItem(new Vaccination("Flu vaccination", Money.of("15.00"), Money.of("12.50")));
        for (TreatmentItem item : course.getItems()) {
            System.out.println("  " + item.getClass().getSimpleName() + ": " + item.getDescription()
                    + " -> getCost() = " + item.getCost());
        }
        System.out.println("  Course " + course.getCourseId() + " for " + mei.getName() + " total: " + course.totalCost());

        heading("10. Bridge pattern: 3 charge types x 3 payment gateways");
        PaymentGateway[] gateways = {new CardGateway("1111", Money.of("5000.00")),
            new CashDesk("Kensington Surgery"), new InsurerDirectBilling(SeedData.THAMES)};
        for (PaymentGateway g : gateways) {
            Payment[] payments = {new TreatmentFeePayment(course, g), new RestartFeePayment(course, g)};
            for (Payment p : payments) {
                p.pay();
                System.out.println("  " + p);
            }
        }
        System.out.println("  (RepeatPrescriptionPayment was shown in section 6.)");

        heading("11. Full audit trail");
        for (String line : lhm.getAuditLog().getEntries()) {
            System.out.println("  " + line);
        }
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    private static void tryOcl(String label, Runnable action) {
        try {
            action.run();
            System.out.println("  " + label + " -> accepted (unexpected)");
        } catch (OclViolationException e) {
            System.out.println("  " + label + " -> REJECTED " + e.getMessage());
        }
    }
}
