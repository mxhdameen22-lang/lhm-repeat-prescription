package lhm.model;

import java.time.LocalDate;

/** A surgeon: prescribes mainly short post-operative courses. */
public class Surgeon extends Practitioner {

    public Surgeon(String id, String name, LocalDate dateOfBirth,
                   String phone, String email, String speciality) {
        super(id, name, dateOfBirth, phone, email, speciality);
    }

    @Override
    public String getRole() {
        return "Surgeon";
    }

    @Override
    public int maxRepeatsAllowed() {
        return 6; // post-operative courses are shorter
    }
}
