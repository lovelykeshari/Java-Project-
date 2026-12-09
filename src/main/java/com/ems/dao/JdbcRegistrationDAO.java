package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Registration;
import com.ems.model.ValidationException;
import com.ems.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** MySQL JDBC implementation of RegistrationDAO using PreparedStatement. */
public class JdbcRegistrationDAO implements RegistrationDAO {

    private static Registration mapRow(ResultSet rs) throws SQLException {
        int rawTicket = rs.getInt("ticket_id");
        Integer ticketId = rs.wasNull() ? null : rawTicket;
        Timestamp ts = rs.getTimestamp("registered_at");
        LocalDateTime registeredAt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
        return new Registration(
                rs.getInt("id"),
                rs.getInt("event_id"),
                rs.getInt("attendee_id"),
                ticketId,
                rs.getInt("quantity"),
                rs.getDouble("total_amount"),
                rs.getString("status"),
                registeredAt
        );
    }

    @Override
    public Registration addRegistration(Registration registration) throws EMSException {
        String checkSql = "SELECT id FROM registrations WHERE event_id=? AND attendee_id=?";
        String insertSql = "INSERT INTO registrations (event_id, attendee_id, ticket_id, quantity, total_amount, status, registered_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setInt(1, registration.eventId());
                check.setInt(2, registration.attendeeId());
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        throw new ValidationException("Attendee is already registered for this event.");
                    }
                }
            }
            LocalDateTime when = registration.registeredAt() != null ? registration.registeredAt() : LocalDateTime.now();
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, registration.eventId());
                ps.setInt(2, registration.attendeeId());
                if (registration.ticketId() == null) {
                    ps.setNull(3, Types.INTEGER);
                } else {
                    ps.setInt(3, registration.ticketId());
                }
                ps.setInt(4, Math.max(1, registration.quantity()));
                ps.setDouble(5, Math.max(0.0, registration.totalAmount()));
                ps.setString(6, registration.status());
                ps.setTimestamp(7, Timestamp.valueOf(when));
                ps.executeUpdate();
                int generatedId = 0;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedId = keys.getInt(1);
                    }
                }
                return new Registration(
                        generatedId,
                        registration.eventId(),
                        registration.attendeeId(),
                        registration.ticketId(),
                        Math.max(1, registration.quantity()),
                        Math.max(0.0, registration.totalAmount()),
                        registration.status(),
                        when
                );
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to add registration: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Registration> findAllRegistrations() throws EMSException {
        String sql = "SELECT id, event_id, attendee_id, ticket_id, quantity, total_amount, status, registered_at "
                + "FROM registrations ORDER BY id DESC";
        List<Registration> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to list registrations: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Registration> findByEvent(int eventId) throws EMSException {
        String sql = "SELECT id, event_id, attendee_id, ticket_id, quantity, total_amount, status, registered_at "
                + "FROM registrations WHERE event_id=? ORDER BY registered_at DESC";
        List<Registration> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to list event registrations: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Registration> findByAttendee(int attendeeId) throws EMSException {
        String sql = "SELECT id, event_id, attendee_id, ticket_id, quantity, total_amount, status, registered_at "
                + "FROM registrations WHERE attendee_id=? ORDER BY registered_at DESC";
        List<Registration> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, attendeeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to list attendee registrations: " + e.getMessage(), e);
        }
    }
}
