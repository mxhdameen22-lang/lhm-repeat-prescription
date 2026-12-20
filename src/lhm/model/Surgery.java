package lhm.model;

/** A surgery where patients can collect their prescriptions. */
public class Surgery {

    private final String id;
    private final String name;
    private final String address;

    public Surgery(String id, String name, String address) {
        this.id = id;
        this.name = name;
        this.address = address;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    @Override
    public String toString() {
        return name;
    }
}
