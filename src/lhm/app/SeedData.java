package lhm.app;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lhm.model.Allergy;
import lhm.model.ClinicalReport;
import lhm.model.Consultant;
import lhm.model.Consultation;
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
 * Test / demonstration data. All people, insurers and amounts are invented.
 * Each patient is set up to exercise one path of the use case:
 *
 *  P1 Aisha  - insured, no allergies            -> issued, insurance applied (6a)
 *  P2 Omar   - no insurance, notifications off  -> issued, full charge, no notice (7a)
 *  P3 Lucy   - allergic to amoxicillin           -> referred to practitioner (4a)
 *  P4 Daniel - past adverse reaction to ibuprofen -> referred (history check)
 *  P5 Grace  - prescription suspended            -> skipped (3a)
 *  P6 Hassan - treatment course cancelled         -> skipped (3a)
 *  P7 Mei    - next issue not due until 20 Dec    -> not picked up
 */
public final class SeedData {

    public static final LocalDate CYCLE_DATE = LocalDate.of(2026, 12, 1);

    public static final Insurer THAMES = new Insurer("Thames Health Insurance");

    public static final Medicine METFORMIN = new Medicine("Metformin 500mg", MedicineForm.TABLET, "metformin", Money.of("0.15"));
    public static final Medicine ATORVASTATIN = new Medicine("Atorvastatin 20mg", MedicineForm.TABLET, "atorvastatin", Money.of("0.25"));
    public static final Medicine AMOXICILLIN = new Medicine("Amoxicillin 500mg", MedicineForm.CAPSULE, "amoxicillin", Money.of("0.30"));
    public static final Medicine IBUPROFEN = new Medicine("Ibuprofen 400mg", MedicineForm.TABLET, "ibuprofen", Money.of("0.10"));
    public static final Medicine SALBUTAMOL = new Medicine("Salbutamol inhaler", MedicineForm.LIQUID, "salbutamol", Money.of("4.50"));
    public static final Medicine INSULIN = new Medicine("Insulin glargine pen", MedicineForm.INJECTION, "insulin glargine", Money.of("12.00"));
    public static final Medicine LEVOTHYROXINE = new Medicine("Levothyroxine 50mcg", MedicineForm.TABLET, "levothyroxine", Money.of("0.05"));

    private SeedData() {
    }

    public static LHMSystem build() {
        LHMSystem lhm = new LHMSystem();

        // surgeries - a prescription can be collected at any of them
        lhm.registerSurgery(new Surgery("S1", "Harley Street Surgery", "10 Harley St, London"));
        lhm.registerSurgery(new Surgery("S2", "Canary Wharf Surgery", "1 Canada Sq, London"));
        lhm.registerSurgery(new Surgery("S3", "Kensington Surgery", "5 High St Kensington, London"));

        // practitioners
        Consultant khan = new Consultant("PR1", "Dr Sarah Khan", LocalDate.of(1978, 3, 2),
                "020 7000 0001", "s.khan@lhm.example", "General Medicine");
        Surgeon patel = new Surgeon("PR2", "Mr James Patel", LocalDate.of(1981, 7, 19),
                "020 7000 0002", "j.patel@lhm.example", "Orthopaedics");
        lhm.registerPractitioner(khan);
        lhm.registerPractitioner(patel);

        // P1 Aisha - insured, main success scenario with insurance
        Patient aisha = patient(lhm, "P1", "Aisha Rahman", 1985, "aisha@mail.example");
        aisha.addPolicy(new InsurancePolicy("TH-1001", THAMES, 0.80, 0.05, Money.of("200.00"),
                LocalDate.of(2027, 6, 30)));
        TreatmentCourse c1 = course("TC-01", aisha, LocalDate.of(2026, 9, 1), 365, khan);
        c1.addItem(new Consultation("Diabetes review", Money.of("120.00")));
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1001", c1, LocalDate.of(2026, 9, 1),
                "Type 2 diabetes and cholesterol", List.of(
                        new PrescriptionLine(METFORMIN, "1 tablet twice a day", 56),
                        new PrescriptionLine(ATORVASTATIN, "1 tablet at night", 28)),
                28, 6, CYCLE_DATE, khan));

        // P2 Omar - no insurance, notifications disabled
        Patient omar = patient(lhm, "P2", "Omar Ali", 1990, "omar@mail.example");
        omar.setNotificationsEnabled(false);
        TreatmentCourse c2 = course("TC-02", omar, LocalDate.of(2026, 10, 1), 365, khan);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1002", c2, LocalDate.of(2026, 10, 1),
                "Type 1 diabetes", List.of(new PrescriptionLine(INSULIN, "10 units at night", 5)),
                30, 3, LocalDate.of(2026, 11, 30), khan));

        // P3 Lucy - allergy conflict
        Patient lucy = patient(lhm, "P3", "Lucy Grant", 1972, "lucy@mail.example");
        lucy.addAllergy(new Allergy("amoxicillin", "severe"));
        TreatmentCourse c3 = course("TC-03", lucy, LocalDate.of(2026, 11, 20), 60, patel);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1003", c3, LocalDate.of(2026, 11, 20),
                "Post-operative infection cover", List.of(new PrescriptionLine(AMOXICILLIN, "1 capsule three times a day", 21)),
                7, 2, CYCLE_DATE, patel));

        // P4 Daniel - previous history conflict
        Patient daniel = patient(lhm, "P4", "Daniel Okafor", 1968, "daniel@mail.example");
        TreatmentCourse old = course("TC-00", daniel, LocalDate.of(2025, 8, 4), 30, patel);
        old.addItem(new ClinicalReport("Discharge report", Money.of("40.00"), "ibuprofen"));
        old.complete(LocalDate.of(2025, 9, 3));
        TreatmentCourse c4 = course("TC-04", daniel, LocalDate.of(2026, 11, 10), 90, patel);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1004", c4, LocalDate.of(2026, 11, 10),
                "Knee pain", List.of(new PrescriptionLine(IBUPROFEN, "1 tablet three times a day", 24)),
                14, 2, CYCLE_DATE, patel));

        // P5 Grace - suspended
        Patient grace = patient(lhm, "P5", "Grace Lee", 2001, "grace@mail.example");
        TreatmentCourse c5 = course("TC-05", grace, LocalDate.of(2026, 6, 1), 365, khan);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1005", c5, LocalDate.of(2026, 6, 1),
                "Asthma", List.of(new PrescriptionLine(SALBUTAMOL, "2 puffs when needed", 1)),
                30, 4, CYCLE_DATE, khan));
        lhm.suspendPrescription("RP-1005", "PR1", "Awaiting asthma review",
                LocalDateTime.of(2026, 11, 25, 10, 0));

        // P6 Hassan - treatment course cancelled
        Patient hassan = patient(lhm, "P6", "Hassan Mirza", 1959, "hassan@mail.example");
        TreatmentCourse c6 = course("TC-06", hassan, LocalDate.of(2026, 5, 1), 180, khan);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1006", c6, LocalDate.of(2026, 5, 1),
                "Thyroid", List.of(new PrescriptionLine(LEVOTHYROXINE, "1 tablet each morning", 28)),
                28, 6, CYCLE_DATE, khan));
        c6.cancel();

        // P7 Mei - not due yet
        Patient mei = patient(lhm, "P7", "Mei Chen", 1995, "mei@mail.example");
        TreatmentCourse c7 = course("TC-07", mei, LocalDate.of(2026, 11, 22), 365, khan);
        lhm.addRepeatPrescription(new RepeatPrescription("RP-1007", c7, LocalDate.of(2026, 11, 22),
                "Thyroid", List.of(new PrescriptionLine(LEVOTHYROXINE, "1 tablet each morning", 28)),
                28, 12, LocalDate.of(2026, 12, 20), khan));

        return lhm;
    }

    private static Patient patient(LHMSystem lhm, String id, String name, int birthYear, String email) {
        Patient p = new Patient(id, name, LocalDate.of(birthYear, 1, 15), "07700 900" + id.substring(1) + "00", email);
        lhm.registerPatient(p);
        return p;
    }

    private static TreatmentCourse course(String id, Patient p, LocalDate start, int days,
                                          lhm.model.Practitioner contact) {
        return new TreatmentCourse(id, p, start, days, contact);
    }
}
