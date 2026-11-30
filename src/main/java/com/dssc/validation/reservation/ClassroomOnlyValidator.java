
package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ClassroomOnlyValidator {

    public String validate(
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) {

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        if (reservationDate == null) {
            return "Please select a reservation date.";
        }

        if (reservationDate.isBefore(today)) {
            return "Reservation date cannot be in the past.";
        }

        if (startTime == null || endTime == null) {
            return "Please select start and end time.";
        }

        if (!startTime.isBefore(endTime)) {
            return "End time must be after start time.";
        }

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        if (!eventStart.isAfter(now)) {
            return "Reservation start time has already passed. Please select a future time.";
        }

        return null;
    }
}
