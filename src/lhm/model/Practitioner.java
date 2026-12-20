package lhm.model;

import java.time.LocalDate;

/**
 * Abstract practitioner. Surgeons and consultants are the concrete kinds.
 * Only practitioners may authorise, suspend, cancel or resume prescriptions.
 */
public abstract class Practitioner extends Person {

    private final String speciality;

    protected Practitioner(String id, String name, LocalDate dateOfBirth,
                           String phone, String email, String speciality) {
        super(id, name, dateOfBirth, phone, email);
        this.speciality = speciality;
    }

    /**
     * The largest number of repeats this kind of practitioner may authorise
     * on one repeat prescription. Each subclass answers differently
     * (polymorphism); the value is checked by OCL rule BR03.
     */
    public abstract int maxRepeatsAllowed();

    /** Records this practitioner as the authoriser of the prescription. */
    public void authorise(Prescription prescription) {
        prescription.setAuthorisedBy(this);
    }

    public String getSpeciality() {
        return speciality;
    }
}
