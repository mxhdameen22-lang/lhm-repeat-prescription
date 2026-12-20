package lhm.events;

/** Things that happen to a repeat prescription that others may care about. */
public enum EventType {
    ISSUED, SKIPPED, REFERRED, REVIEWED, SUSPENDED, CANCELLED, RESUMED, COLLECTED, PAYMENT_FAILED
}
