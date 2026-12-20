package lhm.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.model.Notification;
import lhm.model.Patient;
import lhm.model.Practitioner;

/**
 * Observer pattern - concrete observer. Turns events into notifications:
 * the patient hears when an issue is ready or the prescription is stopped
 * (only if notifications are enabled, alternative flow 7a), and the
 * authorising practitioner hears when a prescription is referred for review.
 */
public class NotificationService implements PrescriptionEventListener {

    private final List<Notification> sent = new ArrayList<>();

    @Override
    public void onEvent(PrescriptionEvent e) {
        Patient patient = e.getPrescription().getPatient();
        Practitioner practitioner = e.getPrescription().getAuthorisedBy();
        switch (e.getType()) {
            case ISSUED:
                notifyPatient(patient, "Your repeat prescription " + e.getIssue().getIssueId()
                        + " is ready to collect at any LHM surgery. Amount to pay: "
                        + e.getIssue().getPatientShare(), e);
                break;
            case SUSPENDED:
            case CANCELLED:
                notifyPatient(patient, "Your repeat prescription " + e.getPrescription().getId()
                        + " has been " + e.getType().name().toLowerCase() + ": " + e.getDetail(), e);
                break;
            case REFERRED:
                send(new Notification("Review needed for " + e.getPrescription().getId() + " ("
                        + patient.getName() + "): " + e.getDetail(), e.getTime(), List.of(practitioner)));
                break;
            default:
                // other events are not notified
                break;
        }
    }

    private void notifyPatient(Patient patient, String message, PrescriptionEvent e) {
        if (patient.isNotificationsEnabled()) {
            send(new Notification(message, e.getTime(), List.of(patient)));
        }
    }

    private void send(Notification n) {
        n.send();
        sent.add(n);
    }

    public List<Notification> getSent() {
        return Collections.unmodifiableList(sent);
    }
}
