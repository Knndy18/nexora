package com.nexora.repository;

import com.nexora.model.RolUsuario;
import com.nexora.model.Usuario;
import com.nexora.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioRepository {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) {
        String sql = "SELECT * FROM usuario WHERE lower(nombre_usuario)=lower(?)";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar usuario: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    public Optional<Usuario> buscarPorId(int id) {
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM usuario WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar usuario: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    public List<Usuario> listarTodos() {
        List<Usuario> usuarios = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM usuario ORDER BY nombres, apellidos")) {
            while (rs.next()) usuarios.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Error al listar usuarios: " + e.getMessage(), e);
        }
        return usuarios;
    }

    public Usuario guardar(Usuario usuario) {
        String sql = "INSERT INTO usuario(nombres,apellidos,nombre_usuario,password_hash,rol,activo,fecha_creacion,ultimo_acceso) VALUES(?,?,?,?,?,?,?,?)";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, usuario.getNombres());
            ps.setString(2, usuario.getApellidos());
            ps.setString(3, usuario.getNombreUsuario());
            ps.setString(4, usuario.getPasswordHash());
            ps.setString(5, usuario.getRol().name());
            ps.setInt(6, usuario.isActivo() ? 1 : 0);
            ps.setString(7, usuario.getFechaCreacion().format(FORMATTER));
            ps.setString(8, usuario.getUltimoAcceso() != null ? usuario.getUltimoAcceso().format(FORMATTER) : null);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) usuario.setId(rs.getInt(1));
            }
            return usuario;
        } catch (SQLException e) {
            throw new RuntimeException("Error al guardar usuario: " + e.getMessage(), e);
        }
    }

    public void actualizar(Usuario usuario) {
        String sql = "UPDATE usuario SET nombres=?,apellidos=?,nombre_usuario=?,password_hash=?,rol=?,activo=?,ultimo_acceso=? WHERE id=?";
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, usuario.getNombres());
            ps.setString(2, usuario.getApellidos());
            ps.setString(3, usuario.getNombreUsuario());
            ps.setString(4, usuario.getPasswordHash());
            ps.setString(5, usuario.getRol().name());
            ps.setInt(6, usuario.isActivo() ? 1 : 0);
            ps.setString(7, usuario.getUltimoAcceso() != null ? usuario.getUltimoAcceso().format(FORMATTER) : null);
            ps.setInt(8, usuario.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar usuario: " + e.getMessage(), e);
        }
    }

    public void actualizarUltimoAcceso(int id) {
        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement ps = conn.prepareStatement("UPDATE usuario SET ultimo_acceso=? WHERE id=?")) {
            ps.setString(1, LocalDateTime.now().format(FORMATTER));
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar último acceso: " + e.getMessage(), e);
        }
    }

    private Usuario map(ResultSet rs) throws SQLException {
        String fechaCreacion = rs.getString("fecha_creacion");
        String ultimoAcceso = rs.getString("ultimo_acceso");
        return new Usuario(
                rs.getInt("id"), rs.getString("nombres"), rs.getString("apellidos"), rs.getString("nombre_usuario"),
                rs.getString("password_hash"), RolUsuario.valueOf(rs.getString("rol")), rs.getInt("activo") == 1,
                fechaCreacion != null ? LocalDateTime.parse(fechaCreacion, FORMATTER) : null,
                ultimoAcceso != null ? LocalDateTime.parse(ultimoAcceso, FORMATTER) : null
        );
    }
}
