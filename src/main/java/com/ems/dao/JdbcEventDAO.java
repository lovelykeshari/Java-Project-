package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.EventStatus;
import com.ems.model.NotFoundException;
import com.ems.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL JDBC implementation of EventDAO using PreparedStatement. */
public class JdbcEventDAO implements EventDAO {

    private static Event mapRow(ResultSet rs) throws SQLException {
        return new Event(
                rs.getInt("id"),
                rs.getInt("organizer_id"),
                rs.getString("title"),
                rs.getString("category"),
                rs.getString("description"),
                rs.getDate("event_date").toLocalDate(),
                rs.getTime("event_time").toLocalTime(),
                rs.getString("venue"),
                rs.getString("city"),
                EventStatus.valueOf(rs.getString("status"))
        );
    }

    @Override
    public Event addEvent(Event event) throws EMSException {
        String sql = "INSERT INTO events (organizer_id, title, category, description, event_date, event_time, venue, city, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, event.getOrganizerId());
            ps.setString(2, event.getTitle());
            ps.setString(3, event.getCategory());
            ps.setString(4, event.getDescription());
            ps.setDate(5, Date.valueOf(event.getDate()));
            ps.setTime(6, Time.valueOf(event.getTime()));
            ps.setString(7, event.getVenue());
            ps.setString(8, event.getCity());
            ps.setString(9, event.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getInt(1));
                }
            }
            return event;
        } catch (SQLException e) {
            throw new EMSException("Failed to insert event: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateEvent(Event event) throws EMSException {
        String sql = "UPDATE events SET title=?, category=?, description=?, event_date=?, event_time=?, venue=?, city=?, status=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, event.getTitle());
            ps.setString(2, event.getCategory());
            ps.setString(3, event.getDescription());
            ps.setDate(4, Date.valueOf(event.getDate()));
            ps.setTime(5, Time.valueOf(event.getTime()));
            ps.setString(6, event.getVenue());
            ps.setString(7, event.getCity());
            ps.setString(8, event.getStatus().name());
            ps.setInt(9, event.getId());
            if (ps.executeUpdate() == 0) {
                throw new NotFoundException("Event not found: " + event.getId());
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to update event: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteEvent(int id) throws EMSException {
        String sql = "DELETE FROM events WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new NotFoundException("Event not found: " + id);
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to delete event: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Event> findEvent(int id) throws EMSException {
        String sql = "SELECT id, organizer_id, title, category, description, event_date, event_time, venue, city, status "
                + "FROM events WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to find event: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Event> findAllEvents() throws EMSException {
        String sql = "SELECT id, organizer_id, title, category, description, event_date, event_time, venue, city, status "
                + "FROM events ORDER BY event_date ASC, id ASC";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to list events: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Event> findByOrganizer(int organizerId) throws EMSException {
        String sql = "SELECT id, organizer_id, title, category, description, event_date, event_time, venue, city, status "
                + "FROM events WHERE organizer_id=? ORDER BY event_date ASC, id ASC";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, organizerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to find organizer events: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Event> findByStatus(EventStatus status) throws EMSException {
        String sql = "SELECT id, organizer_id, title, category, description, event_date, event_time, venue, city, status "
                + "FROM events WHERE status=? ORDER BY event_date ASC, id ASC";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to find events by status: " + e.getMessage(), e);
        }
    }
}
