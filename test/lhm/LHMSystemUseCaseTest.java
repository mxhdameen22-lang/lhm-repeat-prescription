package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import lhm.model.IssueStatus;
import lhm.model.Money;
import lhm.model.Patient;
import lhm.model.PrescriptionIssue;
import lhm.model.RepeatPrescription;
import lhm.payment.CardGateway;
import lhm.payment.CashDesk;
import lhm.system.LHMSystem;
import org.junit.Before;
import org.junit.Test;

/**
 * Integration tests of the "Issue Repeat Prescription" use case through the
 * LHMSystem facade, one test per scenario path in the A1 use case description.
 */
public class LHMSystemUseCaseTest {

    private LHMSystem lhm;

    @Before
    public void setUp() {
        lhm = Fixtures.system();
    }

    @Test
    public void mainSuccessScenarioIssuesDuePrescription() {
        int produced = lhm.runRepeatCycle(Fixtures.DAY);
        assertEquals(1, produced);                               // RP-1 issued, RP-2 referred
        PrescriptionIssue issue = lhm.findIssue("RP-1-1");
        assertEquals(IssueStatus.READY, issue.getStatus());
        assertEquals(2, lhm.find("RP-1").getRepeatsRemaining());
    }

    @Test
    public void chargeAndInsuranceAreCalculated() {
        lhm.runRepeatCycle(Fixtures.DAY);
        PrescriptionIssue issue = lhm.findIssue("RP-1-1");
        assertEquals(Money.of("8.40"), issue.getCharge());       // 56 x 0.15
        assertEquals(Money.of("6.72"), issue.getCover());        // 80 %
        assertEquals(Money.of("2.10"), issue.getPatientShare()); // 8.40 - 6.72 + 5 % surcharge 0.42
        assertNotNull(issue.getPolicy());
    }

    @Test
    public void runningTheCycleTwiceOnTheSameDayDoesNotDuplicate() {
        assertEquals(1, lhm.runRepeatCycle(Fixtures.DAY));
        assertEquals(0, lhm.runRepeatCycle(Fixtures.DAY));
        assertEquals(1, lhm.find("RP-1").getIssues().size());
    }

    @Test
    public void allergyConflictIsReferredNotIssued() {
        lhm.runRepeatCycle(Fixtures.DAY);
        RepeatPrescription rp2 = lhm.find("RP-2");
        assertTrue(rp2.getIssues().isEmpty());
        assertTrue(rp2.isUnderReview());
        Patient p2 = lhm.getPatient("P2");
        assertFalse(lhm.checkAllergies("RP-2", Fixtures.DAY).isEmpty());
        // the authorising practitioner was notified
        assertEquals(1, rp2.getAuthorisedBy().getInbox().size());
        assertTrue(rp2.getAuthorisedBy().getInbox().get(0).getMessage().contains(p2.getName()));
    }

    @Test
    public void referredPrescriptionIsNotReferredAgainNextDay() {
        lhm.runRepeatCycle(Fixtures.DAY);
        lhm.runRepeatCycle(Fixtures.DAY.plusDays(1));
        assertEquals(1, lhm.find("RP-2").getAuthorisedBy().getInbox().size());
    }

    @Test
    public void suspendedPrescriptionIsSkipped() {
        lhm.suspendPrescription("RP-1", "PR1", "Review", Fixtures.DAY.atStartOfDay());
        assertEquals(0, lhm.runRepeatCycle(Fixtures.DAY));
        assertTrue(lhm.find("RP-1").getIssues().isEmpty());
        assertTrue(lhm.getAuditLog().getEntries().stream().anyMatch(e -> e.contains("SKIPPED RP-1")));
    }

    @Test
    public void patientIsNotifiedWhenIssueIsReady() {
        lhm.runRepeatCycle(Fixtures.DAY);
        Patient p1 = lhm.getPatient("P1");
        assertEquals(1, p1.getInbox().size());
        assertTrue(p1.getInbox().get(0).getMessage().contains("RP-1-1"));
    }

    @Test
    public void noNotificationWhenPatientDisabledThem() {
        lhm.getPatient("P1").setNotificationsEnabled(false);
        lhm.runRepeatCycle(Fixtures.DAY);
        assertTrue(lhm.getPatient("P1").getInbox().isEmpty());
    }

    @Test
    public void collectionAtAnySurgeryWithCardPayment() {
        lhm.runRepeatCycle(Fixtures.DAY);
        CardGateway card = new CardGateway("4417", Money.of("100.00"));
        LocalDateTime when = Fixtures.DAY.atTime(15, 0);
        assertTrue(lhm.recordCollection("RP-1-1", "S1", true, card, when));
        PrescriptionIssue issue = lhm.findIssue("RP-1-1");
        assertEquals(IssueStatus.COLLECTED, issue.getStatus());
        assertEquals("Harley Street Surgery", issue.getCollectedAt().getName());
        assertTrue(issue.getPayment().isPaid());
        assertEquals(Money.of("97.90"), card.getAvailableCredit()); // 100 - 2.10
    }

    @Test
    public void failedPaymentLeavesIssueReady() {
        lhm.runRepeatCycle(Fixtures.DAY);
        CardGateway emptyCard = new CardGateway("0000", Money.of("1.00"));
        assertFalse(lhm.recordCollection("RP-1-1", "S1", true, emptyCard, Fixtures.DAY.atTime(15, 0)));
        PrescriptionIssue issue = lhm.findIssue("RP-1-1");
        assertEquals(IssueStatus.READY, issue.getStatus());
        assertNull(issue.getPayment());
        // the patient can still pay another way
        assertTrue(lhm.recordCollection("RP-1-1", "S1", true, new CashDesk("Harley Street"),
                Fixtures.DAY.atTime(15, 5)));
    }

    @Test
    public void listActivePrescriptionsForPatient() {
        List<RepeatPrescription> active = lhm.listActivePrescriptions("P1");
        assertEquals(1, active.size());
        lhm.cancelPrescription("RP-1", "PR1", "Stopped", Fixtures.DAY.atStartOfDay());
        assertTrue(lhm.listActivePrescriptions("P1").isEmpty());
    }

    @Test
    public void insurerRefusesCoverAboveClaimLimitSoPatientPaysInFull() {
        LHMSystem small = new LHMSystem();
        lhm.model.Consultant c = Fixtures.consultant();
        small.registerPractitioner(c);
        Patient p = Fixtures.patient("P9");
        p.addPolicy(Fixtures.policy(new lhm.model.Insurer("Low Cover Ltd"), "5.00")); // limit below 8.40
        small.registerPatient(p);
        small.addRepeatPrescription(Fixtures.metforminRepeat("RP-9", Fixtures.course(p, c), c));
        small.runRepeatCycle(Fixtures.DAY);
        PrescriptionIssue issue = small.findIssue("RP-9-1");
        assertEquals(Money.ZERO, issue.getCover());
        assertEquals(Money.of("8.40"), issue.getPatientShare());
    }
}
