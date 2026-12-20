package lhm.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;

/**
 * A notification sent to one or more people (patients and practitioners).
 * Multiplicity Notification 0..* -- 1..* Person.
 */
public class Notification {

    private final String message;
    private final LocalDateTime sentAt;
    private final List<Person> recipients;

    public Notification(String message, LocalDateTime sentAt, List<? extends Person> recipients) {
        this.message = message;
        this.sentAt = sentAt;
        this.recipients = new ArrayList<>(recipients);
    }

    /** Delivers the message to every recipient's inbox. */
    public void send() {
        Ocl.pre(!recipients.isEmpty(), "BR15", "A notification needs at least one recipient (1..*)");
        for (Person p : recipients) {
            p.receive(this);
        }
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public List<Person> getRecipients() {
        return Collections.unmodifiableList(recipients);
    }

    @Override
    public String toString() {
        return sentAt.toLocalDate() + " " + message;
    }
}
