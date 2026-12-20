package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A patient (the case study calls them clients). A patient has allergies,
 * receives treatment courses and may hold insurance policies.
 */
public class Patient extends Person {

    private final List<Allergy> allergies = new ArrayList<>();          // 1 -- 0..*
    private final List<TreatmentCourse> courses = new ArrayList<>();    // 1 -- 0..*
    private final List<InsurancePolicy> policies = new ArrayList<>();   // 1 -- 0..*
    private boolean notificationsEnabled = true;

    public Patient(String id, String name, LocalDate dateOfBirth, String phone, String email) {
        super(id, name, dateOfBirth, phone, email);
    }

    @Override
    public String getRole() {
        return "Patient";
    }

    public void addAllergy(Allergy allergy) {
        allergies.add(allergy);
    }

    public List<Allergy> getAllergies() {
        return Collections.unmodifiableList(allergies);
    }

    /** Package-private: a course registers itself with its patient. */
    void addCourse(TreatmentCourse course) {
        courses.add(course);
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    /**
     * Previous treatment courses that started between the two dates
     * (inclusive). Used for the "previous history" safety check.
     */
    public List<TreatmentCourse> getPreviousHistory(LocalDate from, LocalDate to) {
        List<TreatmentCourse> result = new ArrayList<>();
        for (TreatmentCourse c : courses) {
            if (!c.getStartDate().isBefore(from) && !c.getStartDate().isAfter(to)) {
                result.add(c);
            }
        }
        return result;
    }

    public void addPolicy(InsurancePolicy policy) {
        policies.add(policy);
    }

    public List<InsurancePolicy> getPolicies() {
        return Collections.unmodifiableList(policies);
    }

    /** The first policy that is valid on the given date, if any. */
    public Optional<InsurancePolicy> getValidPolicy(LocalDate date) {
        for (InsurancePolicy p : policies) {
            if (p.isValidOn(date)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }
}
