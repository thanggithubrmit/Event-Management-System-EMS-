package com.group3.ems.utils;

/**
 * @author group3
 */


import com.group3.ems.models.enums.Role;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LocalStorageUtil {

    private static final Path STORAGE_PATH = Paths.get("localstorage", "current_user_details.txt");
    private static final String LAST_LOGIN_KEY = "last_login_at=";

    private LocalStorageUtil() {
    }

    public static void saveCurrentUser(long personId, String fullName, String username, Role role, String email) {
        try {
            Files.createDirectories(STORAGE_PATH.getParent());
            // Preserve last_login_at if present (Option B)
            String lastLoginLine = null;
            try {
                if (Files.exists(STORAGE_PATH)) {
                    for (String line : Files.readAllLines(STORAGE_PATH)) {
                        if (line != null && line.startsWith(LAST_LOGIN_KEY)) {
                            lastLoginLine = line.trim();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            List<String> lines = new ArrayList<>(List.of(
                    "FullName: " + (fullName != null ? fullName : ""),
                    "Username: " + username,
                    "Email: " + (email != null ? email : ""),
                    "PersonId: " + personId,
                    "Role: " + role.name()
            ));
            if (lastLoginLine != null && !lastLoginLine.isBlank()) {
                lines.add(lastLoginLine);
            }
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
                if (line == null) continue;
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

    public static Optional<LocalDateTime> readLastLoginAt() {
        if (!Files.exists(STORAGE_PATH)) {
            return Optional.empty();
        }
        try {
            for (String line : Files.readAllLines(STORAGE_PATH)) {
                if (line != null && line.startsWith(LAST_LOGIN_KEY)) {
                    String raw = line.substring(LAST_LOGIN_KEY.length()).trim();
                    if (raw.isBlank()) return Optional.empty();
                    try {
                        return Optional.of(LocalDateTime.parse(raw));
                    } catch (DateTimeParseException ignored) {
                        return Optional.empty();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    public static void writeLastLoginAt(LocalDateTime time) {
        if (time == null) return;
        try {
            Files.createDirectories(STORAGE_PATH.getParent());
            List<String> lines = Files.exists(STORAGE_PATH) ? new ArrayList<>(Files.readAllLines(STORAGE_PATH)) : new ArrayList<>();
            String newLine = LAST_LOGIN_KEY + time.toString(); // ISO-8601 LocalDateTime
            boolean replaced = false;
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line != null && line.startsWith(LAST_LOGIN_KEY)) {
                    lines.set(i, newLine);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                lines.add(newLine);
            }
            Files.write(STORAGE_PATH, lines);
        } catch (Exception ignored) {
        }
    }

    public static Role getCurrentRoleOrAnonymous() {
        return loadCurrentUser()
                .map(CurrentUserContext::role)
                .orElse(Role.VISITOR);
    }

    public record CurrentUserContext(long personId, String fullName, String username, Role role, String email) {
    }
}
