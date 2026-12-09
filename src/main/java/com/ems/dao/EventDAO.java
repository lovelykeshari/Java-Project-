package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Event;
import com.ems.model.EventStatus;

import java.util.List;
import java.util.Optional;

public interface EventDAO {
    Event addEvent(Event event) throws EMSException;

    void updateEvent(Event event) throws EMSException;

    void deleteEvent(int id) throws EMSException;

    Optional<Event> findEvent(int id) throws EMSException;

    List<Event> findAllEvents() throws EMSException;

    List<Event> findByOrganizer(int organizerId) throws EMSException;

    List<Event> findByStatus(EventStatus status) throws EMSException;
}
