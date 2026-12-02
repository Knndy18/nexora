package com.nexora.auth;

import com.nexora.model.RolUsuario;
import com.nexora.model.Usuario;

import java.util.Optional;

public final class SesionActual {
    private static Usuario usuario;

    private SesionActual() {}

    public static void iniciar(Usuario usuarioAutenticado) {
        usuario = usuarioAutenticado;
    }

    public static void cerrar() {
        usuario = null;
    }

    public static Optional<Usuario> getUsuario() {
        return Optional.ofNullable(usuario);
    }

    public static boolean estaAutenticado() {
        return usuario != null && usuario.isActivo();
    }

    public static boolean esAdministrador() {
        return estaAutenticado() && usuario.getRol() == RolUsuario.ADMINISTRADOR;
    }

    public static Integer getUsuarioId() {
        return estaAutenticado() ? usuario.getId() : null;
    }
}
