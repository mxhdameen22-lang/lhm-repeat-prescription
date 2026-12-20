package lhm.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer pattern - second concrete observer. Keeps an audit trail of every
 * event (risk R1 in the A1 risk register asks for an audit of every change).
 */
public class AuditLog implements PrescriptionEventListener {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void onEvent(PrescriptionEvent e) {
        entries.add(e.getTime().toLocalDate() + " " + e.getType() + " " + e.getPrescription().getId()
                + (e.getIssue() != null ? " (" + e.getIssue().getIssueId() + ")" : "")
                + (e.getDetail() != null ? " - " + e.getDetail() : ""));
    }

    public List<String> getEntries() {
        return Collections.unmodifiableList(entries);
    }
}
