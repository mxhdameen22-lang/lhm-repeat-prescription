package lhm.model;

import java.time.LocalDateTime;

/** One entry in the history of a repeat prescription: who changed it, when and why. */
public class StatusChange {

    private final LocalDateTime changedOn;
    private final PrescriptionStatus newStatus;
    private final String reason;
    private final Practitioner changedBy;   // multiplicity 1

    public StatusChange(LocalDateTime changedOn, PrescriptionStatus newStatus,
                        String reason, Practitioner changedBy) {
        this.changedOn = changedOn;
        this.newStatus = newStatus;
        this.reason = reason;
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedOn() {
        return changedOn;
    }

    public PrescriptionStatus getNewStatus() {
        return newStatus;
    }

    public String getReason() {
        return reason;
    }

    public Practitioner getChangedBy() {
        return changedBy;
    }

    @Override
    public String toString() {
        return changedOn.toLocalDate() + " " + newStatus + " by " + changedBy.getName() + ": " + reason;
    }
}
