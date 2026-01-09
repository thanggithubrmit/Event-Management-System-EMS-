package com.group3.ems.models;

/**
 * @author group3
 */


import java.time.LocalDate;
import java.time.LocalDateTime;

import com.group3.ems.models.enums.PresenterRole;
import com.group3.ems.models.enums.Role;

public class Presenter extends Person {
    private String bio;
    private PresenterRole presenterRole;

    public Presenter() {
        super();
    }

    public Presenter(long id, String fullName, LocalDate dob, String email, String phone, String username,
                     String passwordHash, Role role, LocalDateTime createdAt, LocalDateTime updatedAt,
                     String bio, PresenterRole presenterRole) {
        super(id, fullName, dob, email, phone, username, passwordHash, role, createdAt, updatedAt);
        this.bio = bio;
        this.presenterRole = presenterRole;
    }


    public Presenter(long id, String fullName, LocalDate dob, String email, String phone, String username,
                     String passwordHash, Role role, String expertiseArea, String bio) {
        this(id, fullName, dob, email, phone, username, passwordHash, role, null, null,
                bio, mapExpertiseToRole(expertiseArea));
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public PresenterRole getPresenterRole() {
        return presenterRole;
    }

    public void setPresenterRole(PresenterRole role) {
        this.presenterRole = role;
    }


    public String getExpertiseArea() {
        return presenterRole != null ? presenterRole.name() : null;
    }

    private static PresenterRole mapExpertiseToRole(String expertiseArea) {
        if (expertiseArea == null || expertiseArea.isBlank()) {
            return PresenterRole.OTHER;
        }
        try {
            return PresenterRole.valueOf(expertiseArea.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PresenterRole.OTHER;
        }
    }
}

