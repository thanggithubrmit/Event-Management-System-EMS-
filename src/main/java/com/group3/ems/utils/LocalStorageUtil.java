package com.group3.ems.utils;

/**
 * @author group3
 */


import com.group3.ems.models.enums.Role;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

public final class LocalStorageUtil {

    private static final Path STORAGE_PATH = Paths.get("localstorage", "current_user_details.txt");

    private LocalStorageUtil() {
    }

    public static void saveCurrentUser(long personId, String fullName, String username, Role role, String email) {
        try {
            Files.createDirectories(STORAGE_PATH.getParent());
            List<String> lines = List.of(
                    "FullName: " + (fullName != null ? fullName : ""),
                    "Username: " + username,
                    "Email: " + (email != null ? email : ""),
                    "PersonId: " + personId,
                    "Role: " + role.name());
            Files.write(STORAGE_PATH, lines);
        } catch (IOException e) {
            // In skeleton mode, ignore or log if desired.
        }
    }

    public static void saveCurrentUser(long personId, String username, Role role, String email) {
        saveCurrentUser(personId, null, username, role, email);
    }

    public static void clearCurrentUser() {
        try {
            if (Files.exists(STORAGE_PATH)) {
                Files.delete(STORAGE_PATH);
            }
        } catch (IOException e) {
            // In skeleton mode, ignore or log if desired.
        }
    }

    public static Optional<CurrentUserContext> loadCurrentUser() {
        if (!Files.exists(STORAGE_PATH)) {
            return Optional.empty();
        }
        try {
            List<String> lines = Files.readAllLines(STORAGE_PATH);
            String fullName = null;
            String username = null;
            String email = null;
            Long personId = null;
            Role role = Role.VISITOR;
            for (String line : lines) {
                if (line.startsWith("FullName:")) {
                    fullName = line.replace("FullName:", "").trim();
                } else if (line.startsWith("Username:")) {
                    username = line.replace("Username:", "").trim();
                } else if (line.startsWith("Email:")) {
                    email = line.replace("Email:", "").trim();
                } else if (line.startsWith("PersonId:")) {
                    personId = Long.parseLong(line.replace("PersonId:", "").trim());
                } else if (line.startsWith("Role:")) {
                    try {
                        role = Role.valueOf(line.replace("Role:", "").trim());
                    } catch (IllegalArgumentException ex) {
                        role = Role.VISITOR;
                    }
                }
            }
            if (username != null && personId != null) {
                if (email != null && email.isEmpty()) email = null;
                return Optional.of(new CurrentUserContext(personId, fullName, username, role, email ));
            }
        } catch (Exception e) {
            // In skeleton mode, ignore or log if desired.
        }
        return Optional.empty();
    }

    public static Role getCurrentRoleOrAnonymous() {
        return loadCurrentUser()
                .map(CurrentUserContext::role)
                .orElse(Role.VISITOR);
    }

    public record CurrentUserContext(long personId, String fullName, String username, Role role, String email) {
    }
}
