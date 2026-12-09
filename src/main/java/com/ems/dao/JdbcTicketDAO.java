package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Ticket;
import com.ems.model.ValidationException;
import com.ems.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL JDBC implementation of TicketDAO using PreparedStatement. */
public class JdbcTicketDAO implements TicketDAO {

    private static Ticket mapRow(ResultSet rs) throws SQLException {
        return new Ticket(
                rs.getInt("id"),
                rs.getInt("event_id"),
                rs.getString("tier_name"),
                rs.getDouble("price"),
                rs.getInt("quantity"),
                rs.getInt("sold"),
                rs.getString("status")
        );
    }

    @Override
    public Ticket addTicket(Ticket ticket) throws EMSException {
        String sql = "INSERT INTO tickets (event_id, tier_name, price, quantity, sold, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ticket.getEventId());
            ps.setString(2, ticket.getTierName());
            ps.setDouble(3, ticket.getPrice());
            ps.setInt(4, ticket.getQuantity());
            ps.setInt(5, ticket.getSold());
            ps.setString(6, ticket.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    ticket.setId(keys.getInt(1));
                }
            }
            return ticket;
        } catch (SQLException e) {
            throw new EMSException("Failed to insert ticket: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateTicket(Ticket ticket) throws EMSException {
        String sql = "UPDATE tickets SET tier_name=?, price=?, quantity=?, status=? WHERE id=? AND sold<=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ticket.getTierName());
            ps.setDouble(2, ticket.getPrice());
            ps.setInt(3, ticket.getQuantity());
            ps.setString(4, ticket.getStatus());
            ps.setInt(5, ticket.getId());
            ps.setInt(6, ticket.getQuantity());
            if (ps.executeUpdate() == 0) {
                throw new ValidationException("Ticket not found or quantity is below tickets already sold.");
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to update ticket: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Ticket> findTicket(int id) throws EMSException {
        String sql = "SELECT id, event_id, tier_name, price, quantity, sold, status FROM tickets WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to find ticket: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Ticket> findTicketsForEvent(int eventId) throws EMSException {
        String sql = "SELECT id, event_id, tier_name, price, quantity, sold, status FROM tickets WHERE event_id=? ORDER BY price ASC, id ASC";
        List<Ticket> list = new ArrayList<>();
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
            throw new EMSException("Failed to list event tickets: " + e.getMessage(), e);
        }
    }
}
