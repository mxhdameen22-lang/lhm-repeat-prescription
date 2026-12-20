package lhm.model;

import java.time.LocalDate;

/** A consultant: may authorise long-term repeat prescriptions. */
public class Consultant extends Practitioner {

    public Consultant(String id, String name, LocalDate dateOfBirth,
                      String phone, String email, String speciality) {
        super(id, name, dateOfBirth, phone, email, speciality);
    }

    @Override
    public String getRole() {
        return "Consultant";
    }

    @Override
    public int maxRepeatsAllowed() {
        return 12; // up to a year of monthly repeats
    }
}
