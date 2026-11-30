package com.dssc.service.reservation;

import com.dssc.model.reservation.ReservationRequest;

/**
 * Chooses the correct ReservationMode for a request.
 */
public class ReservationModeFactory {

    private final ReservationMode classroomOnly =
            new ClassroomOnlyMode();

    private final ReservationMode equipmentOnly =
            new EquipmentOnlyMode();

    private final ReservationMode classroomAndEquipment =
            new ClassroomEquipmentMode(classroomOnly, equipmentOnly);

    /**
     * @return the matching mode, or null when neither a classroom
     *         nor equipment has been selected.
     */
    public ReservationMode forRequest(ReservationRequest request) {

        boolean hasClassroom = request.hasClassroom();
        boolean hasEquipment = request.hasEquipment();

        if (hasClassroom && hasEquipment) {
            return classroomAndEquipment;
        }

        if (hasClassroom) {
            return classroomOnly;
        }

        if (hasEquipment) {
            return equipmentOnly;
        }

        return null;
    }
}
