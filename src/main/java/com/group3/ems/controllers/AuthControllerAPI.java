package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import com.group3.ems.repositories.CheckConstraintViolationException;
import com.group3.ems.repositories.ForeignKeyViolationException;
import com.group3.ems.repositories.UniqueConstraintViolationException;

import java.time.LocalDate;
import java.util.Optional;

public class AuthControllerAPI {

    private final AuthController authController;

    public AuthControllerAPI(AuthController authController) {
        this.authController = authController;
    }

    public LoginResult login(String username, String password) {
        Optional<Person> personOpt = authController.handleLogin(username, password);
        if (personOpt.isPresent()) {
            Person person = personOpt.get();
            return new LoginResult(true, "Login successful", person, person.getRole());
        }
        return new LoginResult(false, "Invalid username or password", null, null);
    }

    public LoginResult register(String fullName,
                                LocalDate dob,
                                String email,
                                String phone,
                                String username,
                                String password,
                                String role) {
        try {
            Person person = authController.handleRegister(fullName, dob, email, phone, username, password, role);
            return new LoginResult(true, "Registration successful", person, person.getRole());
        } catch (Exception e) {
            return new LoginResult(false, friendlyMessage(e), null, null);
        }
    }

    private String friendlyMessage(Exception e) {
        if (e == null) {
            return "Registration failed";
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
        return (msg == null || msg.isBlank()) ? "Registration failed" : msg;
    }

    public record LoginResult(boolean success, String message, Person person, Role role) {
    }
}

