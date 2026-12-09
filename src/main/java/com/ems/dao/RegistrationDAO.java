package com.ems.dao;

import com.ems.model.EMSException;
import com.ems.model.Registration;

import java.util.List;

public interface RegistrationDAO {
    Registration addRegistration(Registration registration) throws EMSException;

    List<Registration> findAllRegistrations() throws EMSException;

    List<Registration> findByEvent(int eventId) throws EMSException;

    List<Registration> findByAttendee(int attendeeId) throws EMSException;
}
