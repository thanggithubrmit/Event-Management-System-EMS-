package com.group3.ems.controllers;

/**
 * @author group3
 */


import com.group3.ems.models.Person;
import com.group3.ems.repositories.CheckConstraintViolationException;
import com.group3.ems.repositories.ForeignKeyViolationException;
import com.group3.ems.repositories.UniqueConstraintViolationException;

import java.util.List;
import java.util.Optional;

public class PersonControllerAPI {

    private final PersonController personController;

    public PersonControllerAPI(PersonController personController) {
        this.personController = personController;
    }

    public PersonResult loadUserDetails(long id) {
        Optional<Person> personOpt = personController.loadUserDetails(id);
        return personOpt.map(p -> new PersonResult(true, "OK", p))
                .orElseGet(() -> new PersonResult(false, "User not found", null));
    }

    public List<Person> getListUsers() {
        return personController.getListUsers();
    }

    public PersonResult createUser(Person person) {
        try {
            Person saved = personController.createUser(person);
            return new PersonResult(true, "Created", saved);
        } catch (Exception e) {
            return new PersonResult(false, friendlyMessage(e), null);
        }
    }

    public PersonResult updateUser(Person person) {
        try {
            Person saved = personController.updateUser(person);
            return new PersonResult(true, "Updated", saved);
        } catch (Exception e) {
            return new PersonResult(false, friendlyMessage(e), null);
        }
    }

    public boolean deleteUser(long id) {
        try {
            personController.deleteUser(id);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public record PersonResult(boolean success, String message, Person person) {
    }

    private String friendlyMessage(Exception e) {
        if (e == null) {
            return "Operation failed";
        }
        if (e instanceof UniqueConstraintViolationException u) {
            String c = u.getConstraintName() != null ? u.getConstraintName().toLowerCase() : "";
            if (c.contains("username")) return "Username already exists.";
            if (c.contains("email")) return "Email already exists.";
            return "Duplicate value already exists.";
        }
        if (e instanceof CheckConstraintViolationException) {
            return "Invalid input value (failed validation rules).";
        }
        if (e instanceof ForeignKeyViolationException) {
            return "Invalid reference (related record not found).";
        }
        String msg = e.getMessage();
        return (msg == null || msg.isBlank()) ? "Operation failed" : msg;
    }
}

