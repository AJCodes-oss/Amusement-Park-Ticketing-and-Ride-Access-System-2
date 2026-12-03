package model;

/**
 * ABSTRACTION: anything that can be scanned at a turnstile or ride gate.
 */
public interface Scanable {

    /** @return true if the scan is accepted (the item is valid right now). */
    boolean scan();

    /** @return the code that a scanner reads (e.g. the ticket ID). */
    String getScanCode();
}
