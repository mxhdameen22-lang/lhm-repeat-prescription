package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import lhm.model.Consultant;
import lhm.model.Money;
import lhm.model.Patient;
import lhm.model.PrescriptionIssue;
import lhm.model.PrescriptionStatus;
import lhm.model.RepeatPrescription;
import lhm.model.TreatmentCourse;
import org.junit.Before;
import org.junit.Test;

/** Unit tests for the central domain class RepeatPrescription. */
public class RepeatPrescriptionTest {

    private Consultant khan;
    private TreatmentCourse course;
    private RepeatPrescription rp;

    @Before
    public void setUp() {
        khan = Fixtures.consultant();
        Patient p = Fixtures.patient("P1");
        course = Fixtures.course(p, khan);
        rp = Fixtures.metforminRepeat("RP-1", course, khan);
    }

    @Test
    public void newRepeatPrescriptionIsActiveAndAuthorised() {
        assertEquals(PrescriptionStatus.ACTIVE, rp.getStatus());
        assertEquals(3, rp.getRepeatsRemaining());
        assertSame(khan, rp.getAuthorisedBy());
        assertTrue(course.getItems().contains(rp));
    }

    @Test
    public void isDueOnAndAfterDueDateOnly() {
        assertFalse(rp.isDue(Fixtures.DAY.minusDays(1)));
        assertTrue(rp.isDue(Fixtures.DAY));
        assertTrue(rp.isDue(Fixtures.DAY.plusDays(3)));
    }

    @Test
    public void issueNextCreatesIssueAndMovesScheduleOn() {
        PrescriptionIssue issue = rp.issueNext(Fixtures.DAY);
        assertEquals("RP-1-1", issue.getIssueId());
        assertEquals(2, rp.getRepeatsRemaining());
        assertEquals(Fixtures.DAY.plusDays(28), rp.getNextDueDate());
        assertEquals(1, rp.getIssues().size());
        assertFalse("not due again until the interval passes", rp.isEligible(Fixtures.DAY));
    }

    @Test
    public void lastRepeatCompletesThePrescription() {
        rp.issueNext(Fixtures.DAY);
        rp.issueNext(Fixtures.DAY.plusDays(28));
        rp.issueNext(Fixtures.DAY.plusDays(56));
        assertEquals(0, rp.getRepeatsRemaining());
        assertEquals(PrescriptionStatus.COMPLETED, rp.getStatus());
        assertFalse(rp.isEligible(Fixtures.DAY.plusDays(84)));
    }

    @Test
    public void inactiveCourseMakesPrescriptionIneligible() {
        course.cancel();
        assertFalse(rp.isEligible(Fixtures.DAY));
    }

    @Test
    public void suspendThenResumeRecordsHistory() {
        LocalDateTime t = Fixtures.DAY.atTime(9, 0);
        rp.suspend(khan, "Awaiting blood test", t);
        assertEquals(PrescriptionStatus.SUSPENDED, rp.getStatus());
        assertFalse(rp.isEligible(Fixtures.DAY));
        rp.resume(khan, t.plusDays(1));
        assertEquals(PrescriptionStatus.ACTIVE, rp.getStatus());
        assertEquals(2, rp.getHistory().size());
        assertSame(khan, rp.getHistory().get(0).getChangedBy());
        assertEquals("Awaiting blood test", rp.getHistory().get(0).getReason());
    }

    @Test
    public void cancelFromSuspendedIsAllowed() {
        LocalDateTime t = Fixtures.DAY.atTime(9, 0);
        rp.suspend(khan, "Review", t);
        rp.cancel(khan, "No longer needed", t.plusHours(1));
        assertEquals(PrescriptionStatus.CANCELLED, rp.getStatus());
    }

    @Test
    public void costIsSumOfLines() {
        assertEquals(Money.of("8.40"), rp.getCost());   // 56 x 0.15
    }
}
