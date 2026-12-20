package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import lhm.events.EventType;
import lhm.events.PrescriptionEventListener;
import lhm.model.CheckUp;
import lhm.model.Consultant;
import lhm.model.Money;
import lhm.model.Operation;
import lhm.model.Person;
import lhm.model.Practitioner;
import lhm.model.TreatmentCourse;
import lhm.model.Vaccination;
import lhm.system.LHMSystem;
import org.junit.Test;

/** Tests for the Observer pattern and for polymorphic behaviour. */
public class ObserverAndPolymorphismTest {

    @Test
    public void registeredListenerReceivesEveryEventInOrder() {
        LHMSystem lhm = Fixtures.system();
        List<EventType> seen = new ArrayList<>();
        PrescriptionEventListener spy = e -> seen.add(e.getType());   // a third observer
        lhm.addListener(spy);
        lhm.runRepeatCycle(Fixtures.DAY);
        assertEquals(List.of(EventType.ISSUED, EventType.REFERRED), seen);
    }

    @Test
    public void removedListenerReceivesNothing() {
        LHMSystem lhm = Fixtures.system();
        List<EventType> seen = new ArrayList<>();
        PrescriptionEventListener spy = e -> seen.add(e.getType());
        lhm.addListener(spy);
        lhm.removeListener(spy);
        lhm.runRepeatCycle(Fixtures.DAY);
        assertTrue(seen.isEmpty());
    }

    @Test
    public void auditLogRecordsSuspension() {
        LHMSystem lhm = Fixtures.system();
        lhm.suspendPrescription("RP-1", "PR1", "Awaiting tests", Fixtures.DAY.atStartOfDay());
        assertTrue(lhm.getAuditLog().getEntries().get(0).contains("SUSPENDED RP-1 - Awaiting tests"));
    }

    @Test
    public void practitionersAnswerPolymorphically() {
        Practitioner[] staff = {Fixtures.consultant(), Fixtures.surgeon()};
        assertEquals(12, staff[0].maxRepeatsAllowed());
        assertEquals(6, staff[1].maxRepeatsAllowed());
        Person p = staff[1];
        assertEquals("Surgeon", p.getRole());
    }

    @Test
    public void courseTotalsItemsThroughGetCost() {
        Consultant c = Fixtures.consultant();
        TreatmentCourse course = Fixtures.course(Fixtures.patient("P1"), c);
        course.addItem(new Operation("Biopsy", Money.of("450.00"), Money.of("300.00")));   // 750.00
        course.addItem(new Vaccination("Flu", Money.of("15.00"), Money.of("12.50")));       //  27.50
        course.addItem(new CheckUp("Annual check", Money.of("80.00")));                     //  80.00
        Fixtures.metforminRepeat("RP-1", course, c);                                        //   8.40
        assertEquals(Money.of("865.90"), course.totalCost());
    }

    @Test
    public void completingCourseRecordsFinalCostAndDate() {
        Consultant c = Fixtures.consultant();
        TreatmentCourse course = Fixtures.course(Fixtures.patient("P1"), c);
        course.addItem(new CheckUp("Annual check", Money.of("80.00")));
        course.complete(Fixtures.DAY);
        assertEquals(Money.of("80.00"), course.getFinalCost());
        assertEquals(Fixtures.DAY, course.getCompletionDate());
    }
}
