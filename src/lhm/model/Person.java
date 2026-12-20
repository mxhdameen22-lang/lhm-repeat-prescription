package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for every person the system knows about
 * (patients and practitioners). Holds the shared contact details and the
 * inbox of notifications that have been sent to the person.
 */
public abstract class Person {

    private final String id;
    private final String name;
    private final LocalDate dateOfBirth;
    private String phone;
    private String email;
    private final List<Notification> inbox = new ArrayList<>();

    protected Person(String id, String name, LocalDate dateOfBirth, String phone, String email) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("A person needs an id and a name");
        }
        this.id = id;
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.email = email;
    }

    /** Each subclass describes its own role (polymorphism). */
    public abstract String getRole();

    public String getContactDetails() {
        return name + " <" + email + ">, tel " + phone;
    }

    /** Called by Notification.send() to deliver a message. */
    void receive(Notification notification) {
        inbox.add(notification);
    }

    public List<Notification> getInbox() {
        return Collections.unmodifiableList(inbox);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public String toString() {
        return getRole() + " " + name + " (" + id + ")";
    }
}
