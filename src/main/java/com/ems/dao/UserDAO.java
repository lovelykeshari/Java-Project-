package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.User;

import java.util.List;
import java.util.Optional;

public interface UserDAO {
    User addUser(User user) throws EMSException;

    void updateUser(User user) throws EMSException;

    void deleteUser(int id) throws EMSException;

    Optional<User> findUser(int id) throws EMSException;

    Optional<User> findUserByEmail(String email) throws EMSException;

    List<User> findAllUsers() throws EMSException;
}
