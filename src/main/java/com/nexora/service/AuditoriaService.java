package com.nexora.service;

import com.nexora.auth.SesionActual;
import com.nexora.model.Auditoria;
import com.nexora.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AuditoriaService {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void registrar(String accion, String entidad, Integer entidadId, String detalle) {
        Integer idUsuario = SesionActual.getUsuarioId();
        String sql = "INSERT INTO auditoria(id_usuario,accion,entidad,entidad_id,detalle,fecha) VALUES(?,?,?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idUsuario != null) ps.setInt(1, idUsuario); else ps.setNull(1, java.sql.Types.INTEGER);
            ps.setString(2, accion);
            ps.setString(3, entidad);
            if (entidadId != null) ps.setInt(4, entidadId); else ps.setNull(4, java.sql.Types.INTEGER);
            ps.setString(5, detalle);
            ps.setString(6, LocalDateTime.now().format(FORMATTER));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar auditoría: " + e.getMessage(), e);
        }
    }
}
