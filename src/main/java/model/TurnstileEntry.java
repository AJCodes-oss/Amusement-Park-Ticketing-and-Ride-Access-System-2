package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** One line of the turnstile log: who scanned which ticket, when, and whether entry was granted. */
public class TurnstileEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ticketId;
    private final String visitorName;
    private final String ticketType;
    private final LocalDateTime timestamp;
    private final boolean granted;

    public TurnstileEntry(String ticketId, String visitorName, String ticketType,
                          LocalDateTime timestamp, boolean granted) {
        this.ticketId = ticketId;
        this.visitorName = visitorName;
        this.ticketType = ticketType;
        this.timestamp = timestamp;
        this.granted = granted;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getVisitorName() {
        return visitorName;
    }

    public String getTicketType() {
        return ticketType;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public boolean isGranted() {
        return granted;
    }
}
