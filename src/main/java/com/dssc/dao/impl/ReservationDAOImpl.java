package com.dssc.dao.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQL access for reservation headers and their two workflow child tables.
 *
 * Tables used
 *   reservation             - shared header (code, user, type, purpose, status)
 *   classroom_reservation   - 1:1 classroom schedule
 *   equipment_reservation   - 1:1 equipment borrowing period
 *   v_reservation_overview  - read model used by every SELECT below
 *   classroom / equipment / user / role - joined for display names
 *
 * The DAO returns the flat {@link Reservation} object because the existing
 * JavaFX screens consume it as a view model. The database itself stays
 * normalized: no classroom schedule is stored on equipment records.
 *
 * Called by ReservationServiceImpl; every connection is supplied by
 * DatabaseConnection and closed with try-with-resources.
 */
public class ReservationDAOImpl implements ReservationDAO {

    private static final String BASE_SELECT = """
            SELECT v.*
            FROM v_reservation_overview v
            """;

    // =========================================================
    // RETRIEVE
    // =========================================================

    @Override
    public List<Reservation> getAllReservations() throws SQLException {
        List<Reservation> reservations = new ArrayList<>();
        String sql = BASE_SELECT + " ORDER BY v.created_at DESC, v.reservation_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                reservations.add(mapResultSet(resultSet));
            }
        }
        return reservations;
    }

    @Override
    public List<Reservation> getReservationsByUserId(int userId) throws SQLException {
        List<Reservation> reservations = new ArrayList<>();
        String sql = BASE_SELECT
                + " WHERE v.user_id = ? ORDER BY v.created_at DESC, v.reservation_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }
        return reservations;
    }

    @Override
    public Reservation findById(int reservationId) throws SQLException {
        String sql = BASE_SELECT + " WHERE v.reservation_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapResultSet(resultSet) : null;
            }
        }
    }

    @Override
    public Reservation findByCode(String reservationCode) throws SQLException {
        String sql = BASE_SELECT + " WHERE v.reservation_code = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reservationCode);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapResultSet(resultSet) : null;
            }
        }
    }

    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId, LocalDate reservationDate) throws SQLException {

        List<Reservation> reservations = new ArrayList<>();
        // Pending and Approved classroom reservations occupy the room.
        String sql = BASE_SELECT
                + """
                   WHERE v.classroom_id = ?
                     AND v.reservation_date = ?
                     AND v.status IN ('Pending', 'Approved')
                   ORDER BY v.start_time ASC
                  """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classroomId);
            statement.setDate(2, Date.valueOf(reservationDate));
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }
        return reservations;
    }

    // =========================================================
    // INSERT (header + exactly the matching child row)
    // =========================================================

    /**
     * Inserts one reservation row and its workflow-specific child row inside
     * the transaction owned by the service.
     *
     * Table access:
     *   reservation            - inserts the common fields
     *   classroom_reservation  - inserted when a classroom schedule is present
     *   equipment_reservation  - inserted when a borrowing period is present
     *
     * @return the generated reservation_id
     */
    @Override
    public int addReservation(Connection connection, Reservation reservation)
            throws SQLException {

        String insertHeader = """
                INSERT INTO reservation
                    (reservation_code, user_id, reservation_type, purpose, status)
                VALUES (?, ?, ?, ?, 'Pending')
                """;

        int reservationId;
        try (PreparedStatement statement = connection.prepareStatement(
                insertHeader, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, reservation.getReservationCode());
            statement.setInt(2, reservation.getUserId());
            statement.setString(3, resolveType(reservation));
            statement.setString(4, reservation.getPurpose());
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Creating reservation failed: no row was inserted.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating reservation failed: no ID was generated.");
                }
                reservationId = keys.getInt(1);
            }
        }

        if (reservation.getClassroomId() != null
                && reservation.getReservationDate() != null
                && reservation.getStartTime() != null
                && reservation.getEndTime() != null) {
            insertClassroomPart(connection, reservationId, reservation);
        }

        if (reservation.getEquipmentBorrowDate() != null
                && reservation.getEquipmentBorrowTime() != null
                && reservation.getReturnDate() != null
                && reservation.getReturnTime() != null) {
            insertEquipmentPart(connection, reservationId, reservation);
        }

        reservation.setReservationId(reservationId);
        return reservationId;
    }

    private void insertClassroomPart(Connection connection, int id, Reservation reservation)
            throws SQLException {
        String sql = """
                INSERT INTO classroom_reservation
                    (reservation_id, classroom_id, reservation_date, start_time, end_time)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, reservation.getClassroomId());
            statement.setDate(3, Date.valueOf(reservation.getReservationDate()));
            statement.setTime(4, Time.valueOf(reservation.getStartTime()));
            statement.setTime(5, Time.valueOf(reservation.getEndTime()));
            statement.executeUpdate();
        }
    }

    private void insertEquipmentPart(Connection connection, int id, Reservation reservation)
            throws SQLException {
        String sql = """
                INSERT INTO equipment_reservation
                    (reservation_id, borrow_date, borrow_time, return_date, return_time)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setDate(2, Date.valueOf(reservation.getEquipmentBorrowDate()));
            statement.setTime(3, Time.valueOf(reservation.getEquipmentBorrowTime()));
            statement.setDate(4, Date.valueOf(reservation.getReturnDate()));
            statement.setTime(5, Time.valueOf(reservation.getReturnTime()));
            statement.executeUpdate();
        }
    }

    private String resolveType(Reservation reservation) {
        if (reservation.getReservationType() != null
                && !reservation.getReservationType().isBlank()) {
            return reservation.getReservationType();
        }
        return reservation.getClassroomId() != null ? "Classroom" : "Equipment";
    }

    // =========================================================
    // ADMIN STATUS UPDATE
    // =========================================================

    @Override
    public boolean updateReservationStatus(
            int reservationId, String status, String adminRemarks, int reviewedBy)
            throws SQLException {

        String sql = """
                UPDATE reservation
                SET status = ?,
                    admin_remarks = ?,
                    reviewed_by = ?,
                    reviewed_at = CURRENT_TIMESTAMP
                WHERE reservation_id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setString(2, adminRemarks);
            statement.setInt(3, reviewedBy);
            statement.setInt(4, reservationId);
            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // AVAILABILITY - legacy combined entry points
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId, LocalDate reservationDate, LocalTime startTime,
            LocalTime endTime, List<ReservationItem> items) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(connection, classroomId, reservationDate,
                    startTime, endTime, items);
        }
    }

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId, LocalDate reservationDate, LocalTime startTime,
            LocalTime endTime, LocalDate returnDate, LocalTime returnTime,
            List<ReservationItem> items) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(connection, classroomId, reservationDate,
                    startTime, endTime, returnDate, returnTime, items);
        }
    }

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId, LocalDate reservationDate, LocalTime startTime,
            LocalTime endTime, LocalDate equipmentBorrowDate, LocalTime equipmentBorrowTime,
            LocalDate returnDate, LocalTime returnTime, List<ReservationItem> items)
            throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(connection, classroomId, reservationDate,
                    startTime, endTime, equipmentBorrowDate, equipmentBorrowTime,
                    returnDate, returnTime, items);
        }
    }

    @Override
    public boolean areResourcesAvailable(
            Connection connection, Integer classroomId, LocalDate reservationDate,
            LocalTime startTime, LocalTime endTime, List<ReservationItem> items)
            throws SQLException {
        boolean hasEquipment = items != null && !items.isEmpty();
        return areResourcesAvailable(connection, classroomId, reservationDate, startTime,
                endTime, hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? reservationDate : null,
                hasEquipment ? endTime : null,
                items);
    }

    @Override
    public boolean areResourcesAvailable(
            Connection connection, Integer classroomId, LocalDate reservationDate,
            LocalTime startTime, LocalTime endTime, LocalDate returnDate,
            LocalTime returnTime, List<ReservationItem> items) throws SQLException {
        boolean hasEquipment = items != null && !items.isEmpty();
        return areResourcesAvailable(connection, classroomId, reservationDate, startTime,
                endTime, hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? returnDate : null,
                hasEquipment ? returnTime : null,
                items);
    }

    /**
     * Combined pre-check kept for the legacy single-record service method.
     * Each part is validated independently, so an equipment request never
     * needs classroom scheduling data.
     */
    @Override
    public boolean areResourcesAvailable(
            Connection connection, Integer classroomId, LocalDate reservationDate,
            LocalTime startTime, LocalTime endTime, LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime, LocalDate returnDate, LocalTime returnTime,
            List<ReservationItem> items) throws SQLException {

        if (connection == null) {
            return false;
        }

        List<ReservationItem> requested = items == null ? List.of() : items;
        boolean hasClassroom = classroomId != null;
        boolean hasEquipment = !requested.isEmpty();

        if (!hasClassroom && !hasEquipment) {
            return false;
        }

        if (hasClassroom && !isClassroomAvailable(
                connection, classroomId, reservationDate, startTime, endTime)) {
            return false;
        }

        if (hasEquipment && !areEquipmentItemsAvailable(
                connection, equipmentBorrowDate, equipmentBorrowTime,
                returnDate, returnTime, requested)) {
            return false;
        }

        return true;
    }

    // =========================================================
    // CLASSROOM AVAILABILITY
    // =========================================================

    /**
     * Checks the classroom status and any overlapping Pending/Approved slot.
     * Reads: classroom, classroom_reservation, reservation.
     */
    @Override
    public boolean isClassroomAvailable(
            Connection connection, Integer classroomId, LocalDate reservationDate,
            LocalTime startTime, LocalTime endTime) throws SQLException {

        if (connection == null || classroomId == null || classroomId <= 0
                || reservationDate == null || startTime == null || endTime == null
                || !startTime.isBefore(endTime)) {
            return false;
        }

        if (reservationDate.isBefore(LocalDate.now())
                || !LocalDateTime.of(reservationDate, startTime).isAfter(LocalDateTime.now())) {
            return false;
        }

        String statusSql = "SELECT status FROM classroom WHERE classroom_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(statusSql)) {
            statement.setInt(1, classroomId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()
                        || !"Active".equalsIgnoreCase(resultSet.getString("status"))) {
                    return false;
                }
            }
        }

        String conflictSql = """
                SELECT COUNT(*)
                FROM classroom_reservation cr
                JOIN reservation r ON r.reservation_id = cr.reservation_id
                WHERE cr.classroom_id = ?
                  AND cr.reservation_date = ?
                  AND r.status IN ('Pending', 'Approved')
                  AND cr.start_time < ?
                  AND cr.end_time > ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(conflictSql)) {
            statement.setInt(1, classroomId);
            statement.setDate(2, Date.valueOf(reservationDate));
            statement.setTime(3, Time.valueOf(endTime));
            statement.setTime(4, Time.valueOf(startTime));
            try (ResultSet resultSet = statement.executeQuery()) {
                return !(resultSet.next() && resultSet.getInt(1) > 0);
            }
        }
    }

    // =========================================================
    // EQUIPMENT AVAILABILITY
    // =========================================================

    /**
     * Remaining stock = equipment.total_quantity minus the quantity already
     * committed to overlapping Pending/Approved equipment reservations.
     * Reads: equipment, equipment_reservation, reservationitem, reservation.
     */
    @Override
    public boolean areEquipmentItemsAvailable(
            Connection connection, LocalDate borrowDate, LocalTime borrowTime,
            LocalDate returnDate, LocalTime returnTime, List<ReservationItem> items)
            throws SQLException {

        List<ReservationItem> requested = items == null ? List.of() : items;

        if (connection == null || requested.isEmpty()
                || borrowDate == null || borrowTime == null
                || returnDate == null || returnTime == null) {
            return false;
        }

        LocalDateTime borrow = LocalDateTime.of(borrowDate, borrowTime);
        LocalDateTime returned = LocalDateTime.of(returnDate, returnTime);

        if (!borrow.isAfter(LocalDateTime.now()) || !borrow.isBefore(returned)) {
            return false;
        }

        Map<Integer, Integer> quantities = new HashMap<>();
        for (ReservationItem item : requested) {
            if (item == null || item.getEquipmentId() <= 0 || item.getQuantity() <= 0) {
                return false;
            }
            quantities.merge(item.getEquipmentId(), item.getQuantity(), Integer::sum);
        }

        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            int equipmentId = entry.getKey();
            int requestedQuantity = entry.getValue();

            String equipmentSql = """
                    SELECT status, total_quantity FROM equipment WHERE equipment_id = ?
                    """;
            int totalQuantity;
            String equipmentStatus;
            try (PreparedStatement statement = connection.prepareStatement(equipmentSql)) {
                statement.setInt(1, equipmentId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return false;
                    }
                    equipmentStatus = resultSet.getString("status");
                    totalQuantity = resultSet.getInt("total_quantity");
                }
            }

            if (!"Active".equalsIgnoreCase(equipmentStatus) || totalQuantity <= 0) {
                return false;
            }

            String reservedSql = """
                    SELECT COALESCE(SUM(ri.quantity), 0)
                    FROM reservationitem ri
                    JOIN equipment_reservation er ON er.reservation_id = ri.equipment_reservation_id
                    JOIN reservation r ON r.reservation_id = er.reservation_id
                    WHERE ri.equipment_id = ?
                      AND r.status IN ('Pending', 'Approved')
                      AND TIMESTAMP(er.borrow_date, er.borrow_time) < TIMESTAMP(?, ?)
                      AND TIMESTAMP(er.return_date, er.return_time) > TIMESTAMP(?, ?)
                    """;
            int reservedQuantity;
            try (PreparedStatement statement = connection.prepareStatement(reservedSql)) {
                statement.setInt(1, equipmentId);
                statement.setDate(2, Date.valueOf(returnDate));
                statement.setTime(3, Time.valueOf(returnTime));
                statement.setDate(4, Date.valueOf(borrowDate));
                statement.setTime(5, Time.valueOf(borrowTime));
                try (ResultSet resultSet = statement.executeQuery()) {
                    reservedQuantity = resultSet.next() ? resultSet.getInt(1) : 0;
                }
            }

            if (requestedQuantity > totalQuantity - reservedQuantity) {
                return false;
            }
        }

        return true;
    }

    // =========================================================
    // MAPPING
    // =========================================================

    private Reservation mapResultSet(ResultSet resultSet) throws SQLException {

        Integer reviewedBy = getNullableInt(resultSet, "reviewed_by");
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        Timestamp reviewedAt = resultSet.getTimestamp("reviewed_at");

        Reservation reservation = new Reservation(
                resultSet.getInt("reservation_id"),
                resultSet.getString("reservation_code"),
                resultSet.getInt("user_id"),
                resultSet.getString("user_name"),
                getNullableInt(resultSet, "classroom_id"),
                resultSet.getString("classroom_name"),
                getNullableDate(resultSet, "reservation_date"),
                getNullableTime(resultSet, "start_time"),
                getNullableTime(resultSet, "end_time"),
                resultSet.getString("status"),
                resultSet.getString("admin_remarks"),
                createdAt != null ? createdAt.toLocalDateTime() : null,
                updatedAt != null ? updatedAt.toLocalDateTime() : null,
                reviewedBy,
                resultSet.getString("reviewer_name"),
                reviewedAt != null ? reviewedAt.toLocalDateTime() : null);

        reservation.setReservationType(resultSet.getString("reservation_type"));
        reservation.setPurpose(resultSet.getString("purpose"));
        reservation.setUserRole(resultSet.getString("user_role"));
        reservation.setUserSchoolId(resultSet.getString("user_school_id"));
        reservation.setEquipmentBorrowDate(getNullableDate(resultSet, "borrow_date"));
        reservation.setEquipmentBorrowTime(getNullableTime(resultSet, "borrow_time"));
        reservation.setReturnDate(getNullableDate(resultSet, "return_date"));
        reservation.setReturnTime(getNullableTime(resultSet, "return_time"));
        return reservation;
    }

    private Integer getNullableInt(ResultSet resultSet, String column) throws SQLException {
        int value = resultSet.getInt(column);
        return resultSet.wasNull() ? null : value;
    }

    private LocalDate getNullableDate(ResultSet resultSet, String column) throws SQLException {
        Date value = resultSet.getDate(column);
        return value != null ? value.toLocalDate() : null;
    }

    private LocalTime getNullableTime(ResultSet resultSet, String column) throws SQLException {
        Time value = resultSet.getTime(column);
        return value != null ? value.toLocalTime() : null;
    }
}
