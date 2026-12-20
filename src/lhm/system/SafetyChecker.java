package lhm.system;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lhm.model.Allergy;
import lhm.model.ClinicalReport;
import lhm.model.Patient;
import lhm.model.PrescriptionLine;
import lhm.model.RepeatPrescription;
import lhm.model.TreatmentCourse;
import lhm.model.TreatmentItem;

/**
 * Checks a repeat prescription against the patient's allergies and previous
 * history (use case step 4, include "Check Allergies and Previous History").
 * Kept in its own class so the safety rules live in one place (risk R1).
 *
 * OCL BR06 (navigation):
 *   context LHMSystem::issueRepeatPrescription(rp : RepeatPrescription, date : Date)
 *   pre noAllergyConflict:
 *     rp.course.patient.allergies->forAll(a |
 *        rp.lines->forAll(l | l.medicine.activeIngredient <> a.substance))
 *   pre noHistoryConflict:
 *     rp.course.patient.courses.items->select(oclIsKindOf(ClinicalReport))
 *        ->forAll(r | rp.lines->forAll(l | l.medicine.activeIngredient <> r.adverseReactionTo))
 */
public class SafetyChecker {

    /** How far back the previous-history check looks. */
    public static final int HISTORY_YEARS = 2;

    /** Returns a list of conflicts; an empty list means it is safe to issue. */
    public List<String> findConflicts(RepeatPrescription rp, LocalDate today) {
        List<String> conflicts = new ArrayList<>();
        Patient patient = rp.getPatient();

        for (PrescriptionLine line : rp.getLines()) {
            String ingredient = line.getMedicine().getActiveIngredient();

            // navigation: patient.allergies
            for (Allergy allergy : patient.getAllergies()) {
                if (allergy.matches(ingredient)) {
                    conflicts.add("Allergy to " + allergy + " - medicine " + line.getMedicine().getName());
                }
            }

            // navigation: patient.courses.items (clinical reports only)
            for (TreatmentCourse past : patient.getPreviousHistory(today.minusYears(HISTORY_YEARS), today)) {
                for (TreatmentItem item : past.getItems()) {
                    if (item instanceof ClinicalReport && ((ClinicalReport) item).recordsReactionTo(ingredient)) {
                        conflicts.add("Previous adverse reaction to " + ingredient + " recorded in course "
                                + past.getCourseId());
                    }
                }
            }
        }
        return conflicts;
    }
}
