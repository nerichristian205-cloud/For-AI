package com.dssc.service.reservation;

import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;

import java.util.List;

/**
 * Strategy for one kind of reservation.
 *
 * Each mode knows:
 *   1. how to validate the form,
 *   2. which records have to be stored,
 *   3. which message to show when everything is available.
 */
public interface ReservationMode {

    String getName();

    /** @return an error message, or null when the request is valid. */
    String validate(ReservationRequest request);

    /**
     * Builds the records to store. The reservation code and user are
     * not set here; the submission step assigns them.
     */
    List<ReservationBooking> buildBookings(ReservationRequest request);

    String getAvailableMessage();
}
