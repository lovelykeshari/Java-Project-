package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Ticket;

import java.util.List;
import java.util.Optional;

public interface TicketDAO {
    Ticket addTicket(Ticket ticket) throws EMSException;

    void updateTicket(Ticket ticket) throws EMSException;

    Optional<Ticket> findTicket(int id) throws EMSException;

    List<Ticket> findTicketsForEvent(int eventId) throws EMSException;
}
