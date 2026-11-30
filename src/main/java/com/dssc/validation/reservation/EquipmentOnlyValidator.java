
package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class EquipmentOnlyValidator {

    public String validate(
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        if (borrowDate == null) {
            return "Please select an equipment borrow date.";
        }

        if (borrowTime == null) {
            return "Please select an equipment borrow time.";
        }

        if (returnDate == null) {
            return "Please select an equipment return date.";
        }

        if (returnTime == null) {
            return "Please select an equipment return time.";
        }

        if (borrowDate.isBefore(today)) {
            return "Equipment borrow date cannot be in the past.";
        }

        LocalDateTime borrowDateTime =
                LocalDateTime.of(borrowDate, borrowTime);

        LocalDateTime returnDateTime =
                LocalDateTime.of(returnDate, returnTime);

        if (!borrowDateTime.isAfter(now)) {
            return "Equipment borrow time has already passed. Please select a future time.";
        }

        if (!borrowDateTime.isBefore(returnDateTime)) {
            return "Equipment return must be later than the borrow schedule.";
        }

        return null;
    }
}
