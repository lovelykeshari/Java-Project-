package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.NotFoundException;
import com.ems.model.Role;
import com.ems.model.User;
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

/** MySQL JDBC implementation of UserDAO using PreparedStatement. */
public class JdbcUserDAO implements UserDAO {

    private static User mapRow(ResultSet rs) throws SQLException {
        User user = User.create(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role"))
        );
        user.setCity(rs.getString("city"));
        user.setPreferences(rs.getString("preferences"));
        user.setStatus(rs.getString("status"));
        return user;
    }

    @Override
    public User addUser(User user) throws EMSException {
        if (findUserByEmail(user.getEmail()).isPresent()) {
            throw new ValidationException("Email already registered: " + user.getEmail());
        }
        String sql = "INSERT INTO users (name, email, password_hash, role, city, preferences, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setString(5, user.getCity());
            ps.setString(6, user.getPreferences());
            ps.setString(7, user.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getInt(1));
                }
            }
            return user;
        } catch (SQLException e) {
            throw new EMSException("Failed to insert user: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateUser(User user) throws EMSException {
        Optional<User> clash = findUserByEmail(user.getEmail());
        if (clash.isPresent() && clash.get().getId() != user.getId()) {
            throw new ValidationException("Email already in use: " + user.getEmail());
        }
        String sql = "UPDATE users SET name=?, email=?, password_hash=?, role=?, city=?, preferences=?, status=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setString(5, user.getCity());
            ps.setString(6, user.getPreferences());
            ps.setString(7, user.getStatus());
            ps.setInt(8, user.getId());
            if (ps.executeUpdate() == 0) {
                throw new NotFoundException("User not found: " + user.getId());
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to update user: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteUser(int id) throws EMSException {
        String sql = "DELETE FROM users WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new NotFoundException("User not found: " + id);
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to delete user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findUser(int id) throws EMSException {
        String sql = "SELECT id, name, email, password_hash, role, city, preferences, status FROM users WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to find user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findUserByEmail(String email) throws EMSException {
        String sql = "SELECT id, name, email, password_hash, role, city, preferences, status FROM users WHERE LOWER(email)=LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new EMSException("Failed to lookup user by email: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAllUsers() throws EMSException {
        String sql = "SELECT id, name, email, password_hash, role, city, preferences, status FROM users ORDER BY id";
        List<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new EMSException("Failed to list users: " + e.getMessage(), e);
        }
    }
}
