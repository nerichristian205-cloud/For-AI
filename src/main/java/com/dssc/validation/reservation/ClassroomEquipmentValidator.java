package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ClassroomEquipmentValidator {

    private final ClassroomOnlyValidator classroomValidator =
            new ClassroomOnlyValidator();

    private final EquipmentOnlyValidator equipmentValidator =
            new EquipmentOnlyValidator();

    public String validate(
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        String classroomError = classroomValidator.validate(
                reservationDate,
                startTime,
                endTime
        );

        if (classroomError != null) {
            return classroomError;
        }

        String equipmentError = equipmentValidator.validate(
                borrowDate,
                borrowTime,
                returnDate,
                returnTime
        );

        if (equipmentError != null) {
            return equipmentError;
        }

        return validateCoverage(
                reservationDate,
                startTime,
                endTime,
                borrowDate,
                borrowTime,
                returnDate,
                returnTime
        );
    }

    /**
     * Only the rules that connect the classroom schedule to the
     * equipment schedule. Both schedules must already be valid on
     * their own.
     */
    public String validateCoverage(
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        LocalDateTime eventEnd =
                LocalDateTime.of(reservationDate, endTime);

        LocalDateTime borrowDateTime =
                LocalDateTime.of(borrowDate, borrowTime);

        LocalDateTime returnDateTime =
                LocalDateTime.of(returnDate, returnTime);

        if (borrowDate.isAfter(reservationDate)) {
            return "Equipment borrow date cannot be later than the reservation date.";
        }

        if (borrowDateTime.isAfter(eventStart)) {
            return "Equipment must be borrowed on or before the reservation start time.";
        }

        if (returnDate.isBefore(reservationDate)) {
            return "Equipment return date cannot be before the reservation date.";
        }

        if (returnDateTime.isBefore(eventEnd)) {
            return "Equipment must be returned on or after the reservation end time.";
        }

        return null;
    }
}
