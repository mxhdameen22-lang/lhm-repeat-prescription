package lhm;

import java.time.LocalDate;
import java.util.List;
import lhm.model.Allergy;
import lhm.model.Consultant;
import lhm.model.InsurancePolicy;
import lhm.model.Insurer;
import lhm.model.Medicine;
import lhm.model.MedicineForm;
import lhm.model.Money;
import lhm.model.Patient;
import lhm.model.PrescriptionLine;
import lhm.model.RepeatPrescription;
import lhm.model.Surgeon;
import lhm.model.Surgery;
import lhm.model.TreatmentCourse;
import lhm.system.LHMSystem;

/**
 * Small, transparent seed data shared by the unit tests. Every test builds
 * its own fresh objects, so no test depends on another.
 */
public final class Fixtures {

    public static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    public static final Medicine METFORMIN =
            new Medicine("Metformin 500mg", MedicineForm.TABLET, "metformin", Money.of("0.15"));
    public static final Medicine AMOXICILLIN =
            new Medicine("Amoxicillin 500mg", MedicineForm.CAPSULE, "amoxicillin", Money.of("0.30"));

    private Fixtures() {
    }

    public static Consultant consultant() {
        return new Consultant("PR1", "Dr Sarah Khan", LocalDate.of(1978, 3, 2),
                "020 7000 0001", "s.khan@lhm.example", "General Medicine");
    }

    public static Surgeon surgeon() {
        return new Surgeon("PR2", "Mr James Patel", LocalDate.of(1981, 7, 19),
                "020 7000 0002", "j.patel@lhm.example", "Orthopaedics");
    }

    public static Patient patient(String id) {
        return new Patient(id, "Test Patient " + id, LocalDate.of(1990, 1, 1), "07700 900000", id + "@mail.example");
    }

    public static TreatmentCourse course(Patient p, Consultant c) {
        return new TreatmentCourse("TC-" + p.getId(), p, LocalDate.of(2026, 9, 1), 365, c);
    }

    /** 56 metformin tablets at GBP 0.15 = GBP 8.40, every 28 days, 3 repeats, due on DAY. */
    public static RepeatPrescription metforminRepeat(String id, TreatmentCourse course, Consultant c) {
        return new RepeatPrescription(id, course, LocalDate.of(2026, 9, 1), "test",
                List.of(new PrescriptionLine(METFORMIN, "1 twice a day", 56)), 28, 3, DAY, c);
    }

    public static InsurancePolicy policy(Insurer insurer, String limit) {
        return new InsurancePolicy("POL-1", insurer, 0.80, 0.05, Money.of(limit), LocalDate.of(2027, 12, 31));
    }

    /** A system with one practitioner, one surgery and two patients:
     *  P1 (insured, RP-1) and P2 (allergic to amoxicillin, RP-2). */
    public static LHMSystem system() {
        LHMSystem lhm = new LHMSystem();
        Consultant khan = consultant();
        lhm.registerPractitioner(khan);
        lhm.registerSurgery(new Surgery("S1", "Harley Street Surgery", "10 Harley St"));

        Patient p1 = patient("P1");
        p1.addPolicy(policy(new Insurer("Thames Health Insurance"), "200.00"));
        lhm.registerPatient(p1);
        lhm.addRepeatPrescription(metforminRepeat("RP-1", course(p1, khan), khan));

        Patient p2 = patient("P2");
        p2.addAllergy(new Allergy("amoxicillin", "severe"));
        lhm.registerPatient(p2);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-2", course(p2, khan), LocalDate.of(2026, 11, 1),
                "test", List.of(new PrescriptionLine(AMOXICILLIN, "1 three times a day", 21)), 7, 2, DAY, khan));
        return lhm;
    }
}
