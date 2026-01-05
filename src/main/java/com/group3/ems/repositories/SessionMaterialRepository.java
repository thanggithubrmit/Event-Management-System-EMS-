package com.group3.ems.repositories;

/**
 * @author group3
 */


import com.group3.ems.models.SessionMaterial;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SessionMaterialRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionMaterialRepository.class);
    private final Connection connection;

    public SessionMaterialRepository(Connection connection) {
        this.connection = connection;
    }

    public void save(SessionMaterial material) {
        String sql = """
                INSERT INTO session_materials (session_id, uploaded_by, file_name, mime_type, file_data)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, material.getSessionId());
            ps.setLong(2, material.getUploadedBy());
            ps.setString(3, material.getFileName());
            ps.setString(4, material.getMimeType());
            ps.setBytes(5, material.getFileData());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.error("Failed to upload session material", e);
            throw new RuntimeException("Upload failed: " + e.getMessage());
        }
    }
}
