package com.dssc.service.reservation;

import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.validation.reservation.ClassroomEquipmentValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * Classroom + Equipment
 *
 * This is NOT a third set of rules. It simply runs the Classroom Only
 * function and the Equipment Only function together, then adds the two
 * rules that connect them:
 *
 *   - Borrow must be on or before the classroom start.
 *   - Return must be on or after the classroom end.
 *
 * The result is stored as two separate records: one classroom record
 * and one equipment record.
 */
public class ClassroomEquipmentMode implements ReservationMode {

    private final ReservationMode classroomMode;
    private final ReservationMode equipmentMode;

    private final ClassroomEquipmentValidator coverageValidator =
            new ClassroomEquipmentValidator();

    public ClassroomEquipmentMode(
            ReservationMode classroomMode,
            ReservationMode equipmentMode
    ) {
        this.classroomMode = classroomMode;
        this.equipmentMode = equipmentMode;
    }

    @Override
    public String getName() {
        return "Classroom + Equipment";
    }

    @Override
    public String validate(ReservationRequest request) {

        String classroomError =
                classroomMode.validate(request.classroomView());

        if (classroomError != null) {
            return classroomError;
        }

        String equipmentError =
                equipmentMode.validate(request.equipmentView());

        if (equipmentError != null) {
            return equipmentError;
        }

        return coverageValidator.validateCoverage(
                request.getReservationDate(),
                request.getStartTime(),
                request.getEndTime(),
                request.getBorrowDate(),
                request.getBorrowTime(),
                request.getReturnDate(),
                request.getReturnTime()
        );
    }

    @Override
    public List<ReservationBooking> buildBookings(
            ReservationRequest request
    ) {

        List<ReservationBooking> bookings = new ArrayList<>();

        bookings.addAll(
                classroomMode.buildBookings(request.classroomView())
        );

        bookings.addAll(
                equipmentMode.buildBookings(request.equipmentView())
        );

        return bookings;
    }

    @Override
    public String getAvailableMessage() {
        return "Your classroom and equipment schedules are available.";
    }
}
