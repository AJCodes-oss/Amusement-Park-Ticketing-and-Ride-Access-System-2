package service;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import model.Booking;

/** Additional state serialized alongside the existing park data. */
final class ParkExtras implements Serializable {
    private static final long serialVersionUID = 1L;

    final Map<String, Booking> bookings = new LinkedHashMap<>();
    final Map<String, Long> wristbands = new LinkedHashMap<>();
    final Map<String, LocalDate> lastExit = new LinkedHashMap<>();
}
