package lhm.events;

/**
 * Observer pattern - Observer interface. LHMSystem (the subject) calls
 * onEvent() for every registered listener without knowing what it does.
 */
public interface PrescriptionEventListener {

    void onEvent(PrescriptionEvent event);
}
