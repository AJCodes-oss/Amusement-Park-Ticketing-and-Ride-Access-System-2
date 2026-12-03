package model;

import java.io.Serializable;

/**
 * ABSTRACTION: common parent of everything a visitor can experience in the park.
 * ENCAPSULATION: fields are private and reached only through validated methods.
 */
public abstract class Attraction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private RideStatus status;

    protected Attraction(String name) {
        setName(name);
        this.status = RideStatus.OPEN;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Attraction name cannot be empty.");
        }
        this.name = name.trim();
    }

    public RideStatus getStatus() {
        return status;
    }

    public void setStatus(RideStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null.");
        }
        this.status = status;
    }

    public boolean isOpen() {
        return status == RideStatus.OPEN;
    }

    /** Each attraction describes its own requirements. */
    public abstract String describe();
}
