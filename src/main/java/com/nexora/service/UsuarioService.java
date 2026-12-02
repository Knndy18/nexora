package com.nexora.service;

import com.nexora.auth.PasswordService;
import com.nexora.auth.SesionActual;
import com.nexora.model.RolUsuario;
import com.nexora.model.Usuario;
import com.nexora.repository.UsuarioRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioService {
    private final UsuarioRepository repository;
    private final PasswordService passwordService;

    public UsuarioService() {
        this(new UsuarioRepository(), new PasswordService());
    }

    public UsuarioService(UsuarioRepository repository, PasswordService passwordService) {
        this.repository = repository;
        this.passwordService = passwordService;
    }

    public Usuario iniciarSesion(String nombreUsuario, String password) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new SecurityException("Ingrese el nombre de usuario.");
        }
        if (password == null || password.isBlank()) {
            throw new SecurityException("Ingrese la contraseña.");
        }

        Usuario usuario = repository.buscarPorNombreUsuario(nombreUsuario.trim())
                .orElseThrow(() -> new SecurityException("Usuario o contraseña incorrectos."));
        if (!usuario.isActivo()) {
            throw new SecurityException("La cuenta está desactivada.");
        }
        if (!passwordService.verificar(password, usuario.getPasswordHash())) {
            throw new SecurityException("Usuario o contraseña incorrectos.");
        }

        usuario.setUltimoAcceso(LocalDateTime.now());
        repository.actualizarUltimoAcceso(usuario.getId());
        return usuario;
    }

    public Usuario registrarUsuario(Usuario usuario, String passwordInicial) {
        exigirAdministrador();
        validarDatosUsuario(usuario);
        if (repository.buscarPorNombreUsuario(usuario.getNombreUsuario()).isPresent()) {
            throw new IllegalArgumentException("El nombre de usuario ya existe.");
        }
        usuario.setPasswordHash(passwordService.hash(passwordInicial));
        usuario.setActivo(true);
        usuario.setFechaCreacion(LocalDateTime.now());
        return repository.guardar(usuario);
    }

    public void actualizarUsuario(Usuario usuario) {
        exigirAdministrador();
        validarDatosUsuario(usuario);
        Usuario existente = repository.buscarPorId(usuario.getId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        if (usuario.getId().equals(SesionActual.getUsuarioId())
                && usuario.getRol() != existente.getRol()) {
            throw new SecurityException("No puede modificar su propio rol.");
        }
        repository.actualizar(usuario);
    }

    public void cambiarPassword(int idUsuario, String passwordActual, String passwordNueva) {
        Usuario usuario = repository.buscarPorId(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        boolean administradorCambiandoOtro = SesionActual.esAdministrador()
                && !Integer.valueOf(idUsuario).equals(SesionActual.getUsuarioId());
        if (!administradorCambiandoOtro && !passwordService.verificar(passwordActual, usuario.getPasswordHash())) {
            throw new SecurityException("La contraseña actual es incorrecta.");
        }

        passwordService.validarPassword(passwordNueva);
        usuario.setPasswordHash(passwordService.hash(passwordNueva));
        repository.actualizar(usuario);
    }

    public void desactivarUsuario(int idUsuario) {
        exigirAdministrador();
        if (idUsuario == SesionActual.getUsuarioId()) {
            throw new SecurityException("No puede desactivar su propia cuenta.");
        }
        Usuario usuario = repository.buscarPorId(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        usuario.setActivo(false);
        repository.actualizar(usuario);
    }

    public List<Usuario> listarUsuarios() {
        exigirAdministrador();
        return repository.listarTodos();
    }

    private void validarDatosUsuario(Usuario usuario) {
        if (usuario.getNombres() == null || usuario.getNombres().isBlank()) {
            throw new IllegalArgumentException("Ingrese los nombres.");
        }
        if (usuario.getApellidos() == null || usuario.getApellidos().isBlank()) {
            throw new IllegalArgumentException("Ingrese los apellidos.");
        }
        if (usuario.getNombreUsuario() == null || usuario.getNombreUsuario().trim().length() < 3) {
            throw new IllegalArgumentException("El nombre de usuario debe tener al menos 3 caracteres.");
        }
        if (usuario.getRol() == null) {
            throw new IllegalArgumentException("Seleccione un rol.");
        }
    }

    private void exigirAdministrador() {
        if (!SesionActual.esAdministrador()) {
            throw new SecurityException("Se requieren permisos de administrador.");
        }
    }
}
