package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Person;
import com.group3.ems.repositories.AuthRepository;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.AuditDetailsBuilder;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.utils.ValidationUtil;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public class AuthService {

    private final AuthRepository authRepository;
    private final AuditLogService auditLogService;
    private static final LocalDate MIN_DOB = LocalDate.of(1900, 1, 1);

    public AuthService(AuthRepository authRepository, AuditLogService auditLogService) {
        this.authRepository = Objects.requireNonNull(authRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
    }

    public Optional<Person> login(String username, String rawPassword) {
        Optional<Person> personOpt = authRepository.login(username, rawPassword);
        if (personOpt.isPresent()) {
            Person person = personOpt.get();
            LocalStorageUtil.saveCurrentUser(person.getId(), person.getFullName(), person.getUsername(), person.getRole(), person.getEmail());
            auditLogService.logAction(
                    person.getId(),
                    AuditActions.LOGIN_SUCCESS,
                    "AUTH",
                    null,
                    java.util.Map.of(
                            "username", username != null ? username : "",
                            "personId", person.getId(),
                            "role", person.getRole() != null ? person.getRole().name() : ""
                    )
            );
        } else {
            auditLogService.logAction(
                    null,
                    AuditActions.LOGIN_FAILED,
                    "AUTH",
                    null,
                    AuditDetailsBuilder.forLoginFailed(username, "INVALID_CREDENTIALS")
            );
        }
        return personOpt;
    }

    public Person register(String fullName,
                           LocalDate dob,
                           String email,
                           String phone,
                           String username,
                           String rawPassword,
                           String role) {
        validateRegistration(fullName, dob, email, phone, username, rawPassword, role);
        Person person = authRepository.registerAccount(fullName, dob, email, phone, username, rawPassword, role);
        LocalStorageUtil.saveCurrentUser(person.getId(), person.getFullName(), person.getUsername(), person.getRole(), person.getEmail());
        auditLogService.logAction(
                person.getId(),
                AuditActions.PERSON_CREATED,
                "PERSON",
                person.getId(),
                java.util.Map.of(
                        "createdBy", "SELF_REGISTER",
                        "role", person.getRole() != null ? person.getRole().name() : "",
                        "username", person.getUsername() != null ? person.getUsername() : ""
                )
        );
        return person;
    }

    public void logout() {
        Long actorId = LocalStorageUtil.loadCurrentUser().map(LocalStorageUtil.CurrentUserContext::personId).orElse(null);
        LocalStorageUtil.clearCurrentUser();
        auditLogService.logAction(
                actorId,
                AuditActions.LOGOUT,
                "AUTH",
                null,
                java.util.Map.of()
        );
    }

    private void validateRegistration(String fullName,
                                      LocalDate dob,
                                      String email,
                                      String phone,
                                      String username,
                                      String password,
                                      String role) {
        if (isBlank(fullName) || isBlank(email) || isBlank(username) || isBlank(password) || isBlank(role)) {
            throw new IllegalArgumentException("Required fields must not be blank");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Validation failed: email - is not valid");
        }
        if (!ValidationUtil.isValidUsername(username)) {
            throw new IllegalArgumentException("Validation failed: username - must be 3-50 characters and contain only letters, numbers, or underscore");
        }
        if (!isBlank(phone) && !ValidationUtil.isValidPhone(phone)) {
            throw new IllegalArgumentException("Validation failed: phone - is not valid");
        }
        if (dob != null) {
            if (dob.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Validation failed: dateOfBirth - must not be in the future");
            }
            if (dob.isBefore(MIN_DOB)) {
                throw new IllegalArgumentException("Validation failed: dateOfBirth - must be on or after " + MIN_DOB);
            }
        }
        // Normalize/validate role early to avoid DB enum errors
        try {
            com.group3.ems.models.enums.Role.valueOf(
                    role.trim().toUpperCase().replace(' ', '_').replace('-', '_'));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported role: " + role);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

