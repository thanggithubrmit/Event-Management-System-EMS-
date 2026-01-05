package com.group3.ems.models;

/**
 * @author group3
 */


import com.group3.ems.models.enums.Role;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Attendee extends Person {

    public Attendee() {
        super();
    }

    public Attendee(long id, String fullName, LocalDate dob, String email, String phone, String username,
                    String passwordHash, Role role, LocalDateTime createdAt, LocalDateTime updatedAt) {
        super(id, fullName, dob, email, phone, username, passwordHash, role, createdAt, updatedAt);
    }
}

