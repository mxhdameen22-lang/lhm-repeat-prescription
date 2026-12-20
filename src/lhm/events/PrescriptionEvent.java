package lhm.events;

import java.time.LocalDateTime;
import lhm.model.PrescriptionIssue;
import lhm.model.RepeatPrescription;

/** An immutable event published by LHMSystem to its listeners. */
public class PrescriptionEvent {

    private final EventType type;
    private final RepeatPrescription prescription;
    private final PrescriptionIssue issue;   // may be null
    private final String detail;
    private final LocalDateTime time;

    public PrescriptionEvent(EventType type, RepeatPrescription prescription,
                             PrescriptionIssue issue, String detail, LocalDateTime time) {
        this.type = type;
        this.prescription = prescription;
        this.issue = issue;
        this.detail = detail;
        this.time = time;
    }

    public EventType getType() {
        return type;
    }

    public RepeatPrescription getPrescription() {
        return prescription;
    }

    public PrescriptionIssue getIssue() {
        return issue;
    }

    public String getDetail() {
        return detail;
    }

    public LocalDateTime getTime() {
        return time;
    }
}
