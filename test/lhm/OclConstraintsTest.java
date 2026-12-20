package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lhm.model.Consultant;
import lhm.model.Insurer;
import lhm.model.InsurancePolicy;
import lhm.model.Money;
import lhm.model.Notification;
import lhm.model.Patient;
import lhm.model.PrescriptionIssue;
import lhm.model.PrescriptionLine;
import lhm.model.RepeatPrescription;
import lhm.model.Surgeon;
import lhm.model.TreatmentCourse;
import lhm.ocl.OclViolationException;
import lhm.payment.CashDesk;
import lhm.payment.Payment;
import lhm.payment.RepeatPrescriptionPayment;
import lhm.system.LHMSystem;
import org.junit.Before;
import org.junit.Test;

/**
 * One or more tests per OCL business rule (BR01 - BR15). Each test checks
 * both that the right rule id is reported and, where relevant, that the
 * valid case is accepted. These tests are the executable form of Task 2.
 */
public class OclConstraintsTest {

    private Consultant khan;
    private Patient patient;
    private TreatmentCourse course;

    @Before
    public void setUp() {
        khan = Fixtures.consultant();
        patient = Fixtures.patient("P1");
        course = Fixtures.course(patient, khan);
    }

    /** Runs the action and checks that the given rule is the one broken. */
    private static void expectRule(String ruleId, Runnable action) {
        try {
            action.run();
            fail("Expected OCL rule " + ruleId + " to be violated");
        } catch (OclViolationException e) {
            assertEquals(ruleId, e.getRuleId());
        }
    }

    private RepeatPrescription repeat(int interval, int repeats) {
        return new RepeatPrescription("RP-T", course, Fixtures.DAY, "t",
                List.of(new PrescriptionLine(Fixtures.METFORMIN, "x", 10)), interval, repeats, Fixtures.DAY, khan);
    }

    // BR01 inv: intervalDays >= 1 and repeatsRemaining >= 0
    @Test
    public void br01IntervalMustBeAtLeastOneDay() {
        expectRule("BR01", () -> repeat(0, 3));
    }

    @Test
    public void br01RepeatsCannotBeNegative() {
        expectRule("BR01", () -> repeat(28, -1));
    }

    // BR02 inv: lines->notEmpty()  (multiplicity 1..*)
    @Test(expected = OclViolationException.class)
    public void br02PrescriptionNeedsAtLeastOneLine() {
        new RepeatPrescription("RP-T", course, Fixtures.DAY, "t", List.of(), 28, 3, Fixtures.DAY, khan);
    }

    // BR03 inv (navigation): repeatsRemaining <= authorisedBy.maxRepeatsAllowed()
    @Test
    public void br03SurgeonLimitedToSixRepeatsConsultantToTwelve() {
        Surgeon patel = Fixtures.surgeon();
        expectRule("BR03", () -> new RepeatPrescription("RP-S", course, Fixtures.DAY, "t",
                List.of(new PrescriptionLine(Fixtures.METFORMIN, "x", 10)), 28, 7, Fixtures.DAY, patel));
        assertEquals(12, repeat(28, 12).getRepeatsRemaining());   // boundary accepted for a consultant
        expectRule("BR03", () -> repeat(28, 13));
    }

    // BR04 pre: eligible on the date
    @Test
    public void br04CannotIssueBeforeDueDate() {
        RepeatPrescription rp = repeat(28, 3);
        expectRule("BR04", () -> rp.issueNext(Fixtures.DAY.minusDays(1)));
    }

    @Test
    public void br04CannotIssueWhenNoRepeatsLeft() {
        RepeatPrescription rp = repeat(28, 0);
        expectRule("BR04", () -> rp.issueNext(Fixtures.DAY));
    }

    // BR05 post: schedule moves on by exactly one interval and one repeat
    @Test
    public void br05PostConditionHoldsAfterIssue() {
        RepeatPrescription rp = repeat(14, 2);
        int before = rp.getRepeatsRemaining();
        LocalDate dueBefore = rp.getNextDueDate();
        rp.issueNext(Fixtures.DAY);
        assertEquals(before - 1, rp.getRepeatsRemaining());
        assertEquals(dueBefore.plusDays(14), rp.getNextDueDate());
        assertEquals(1, rp.getIssues().size());
    }

    // BR06 pre (navigation): no allergy or history conflict
    @Test
    public void br06CannotIssueAgainstAnAllergy() {
        LHMSystem lhm = Fixtures.system();
        expectRule("BR06", () -> lhm.issueRepeatPrescription("RP-2", Fixtures.DAY));
    }

    // BR07 pre: a practitioner and a reason are required
    @Test
    public void br07SuspendNeedsPractitionerAndReason() {
        RepeatPrescription rp = repeat(28, 3);
        LocalDateTime t = Fixtures.DAY.atStartOfDay();
        expectRule("BR07", () -> rp.suspend(null, "reason", t));
        expectRule("BR07", () -> rp.suspend(khan, "  ", t));
    }

    @Test
    public void br07UnknownPractitionerRejectedBySystem() {
        LHMSystem lhm = Fixtures.system();
        expectRule("BR07", () -> lhm.cancelPrescription("RP-1", "NOBODY", "x", Fixtures.DAY.atStartOfDay()));
    }

    // BR08 pre: valid status transitions; CANCELLED is final
    @Test
    public void br08CancelledPrescriptionCannotBeResumedOrSuspended() {
        RepeatPrescription rp = repeat(28, 3);
        LocalDateTime t = Fixtures.DAY.atStartOfDay();
        rp.cancel(khan, "stopped", t);
        expectRule("BR08", () -> rp.resume(khan, t));
        expectRule("BR08", () -> rp.suspend(khan, "again", t));
        expectRule("BR08", () -> rp.cancel(khan, "again", t));
    }

    @Test
    public void br08ActivePrescriptionCannotBeResumed() {
        RepeatPrescription rp = repeat(28, 3);
        expectRule("BR08", () -> rp.resume(khan, Fixtures.DAY.atStartOfDay()));
    }

    // BR09 inv: quantity > 0 and exactly one medicine
    @Test
    public void br09LineQuantityMustBePositive() {
        expectRule("BR09", () -> new PrescriptionLine(Fixtures.METFORMIN, "x", 0));
        expectRule("BR09", () -> new PrescriptionLine(Fixtures.METFORMIN, "x", -5));
        expectRule("BR09", () -> new PrescriptionLine(null, "x", 5));
    }

    // BR10 post: charge = sum(quantity * unitCost)
    @Test
    public void br10ChargeEqualsSumOfLines() {
        LHMSystem lhm = Fixtures.system();
        lhm.runRepeatCycle(Fixtures.DAY);
        assertEquals(Money.of("8.40"), lhm.calculateCharge("RP-1-1"));
    }

    // BR11 inv/post: cover rate 0..1, surcharge >= 0, 0 <= cover <= charge
    @Test
    public void br11PolicyRatesMustBeValid() {
        Insurer ins = new Insurer("X");
        LocalDate until = LocalDate.of(2027, 1, 1);
        expectRule("BR11", () -> new InsurancePolicy("P", ins, 1.5, 0, Money.of("100"), until));
        expectRule("BR11", () -> new InsurancePolicy("P", ins, -0.1, 0, Money.of("100"), until));
        expectRule("BR11", () -> new InsurancePolicy("P", ins, 0.5, -0.01, Money.of("100"), until));
    }

    @Test
    public void br11CoverNeverExceedsCharge() {
        Insurer ins = new Insurer("Full Cover");
        InsurancePolicy full = new InsurancePolicy("P", ins, 1.0, 0, Money.of("1000"), LocalDate.of(2027, 1, 1));
        PrescriptionIssue issue = repeat(28, 3).issueNext(Fixtures.DAY);
        issue.setCharge(Money.of("8.40"));
        assertEquals(Money.of("8.40"), full.calculateCover(issue));
    }

    // BR12 pre: READY, surgery given and ID checked
    @Test
    public void br12CollectionNeedsIdCheckAndReadyIssue() {
        LHMSystem lhm = Fixtures.system();
        lhm.runRepeatCycle(Fixtures.DAY);
        CashDesk cash = new CashDesk("Harley Street");
        LocalDateTime t = Fixtures.DAY.atTime(12, 0);
        expectRule("BR12", () -> lhm.recordCollection("RP-1-1", "S1", false, cash, t));
        expectRule("BR12", () -> lhm.recordCollection("RP-1-1", "NOWHERE", true, cash, t));
        assertTrue(lhm.recordCollection("RP-1-1", "S1", true, cash, t));
        expectRule("BR12", () -> lhm.findIssue("RP-1-1").markCollected(lhm.getSurgery("S1"), true, t));
    }

    // BR13 inv: issues->isUnique(issuedOn)
    @Test
    public void br13OnlyOneIssuePerDay() {
        RepeatPrescription rp = new RepeatPrescription("RP-D", course, Fixtures.DAY, "t",
                List.of(new PrescriptionLine(Fixtures.METFORMIN, "x", 1)), 1, 5, Fixtures.DAY.minusDays(3), khan);
        rp.issueNext(Fixtures.DAY);          // catching up: next due becomes DAY-2, still due
        expectRule("BR13", () -> rp.issueNext(Fixtures.DAY));
    }

    // BR14 pre: amount > 0 and not already paid
    @Test
    public void br14PaymentCannotBeTakenTwice() {
        PrescriptionIssue issue = repeat(28, 3).issueNext(Fixtures.DAY);
        issue.setCharge(Money.of("8.40"));
        Payment p = new RepeatPrescriptionPayment(issue, new CashDesk("S1"));
        assertTrue(p.pay());
        expectRule("BR14", p::pay);
    }

    @Test
    public void br14ZeroPaymentRejected() {
        PrescriptionIssue issue = repeat(28, 3).issueNext(Fixtures.DAY);   // charge still 0
        Payment p = new RepeatPrescriptionPayment(issue, new CashDesk("S1"));
        expectRule("BR14", p::pay);
    }

    // BR15 multiplicity: Notification 0..* -- 1..* Person
    @Test
    public void br15NotificationNeedsARecipient() {
        Notification n = new Notification("hello", Fixtures.DAY.atStartOfDay(), List.of());
        expectRule("BR15", n::send);
    }
}
