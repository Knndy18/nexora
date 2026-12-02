package com.nexora.service;

import com.nexora.auth.SesionActual;
import com.nexora.repository.UsuarioRepository;
import com.nexora.util.DatabaseConnection;
import com.nexora.util.DatabaseInitializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MermaServiceTest {
    @BeforeEach
    void setup() {
        new File("target/test_dbs").mkdirs();
        DatabaseConnection.setDatabaseUrl("jdbc:sqlite:target/test_dbs/merma_" + UUID.randomUUID() + ".db");
        DatabaseInitializer.initialize();
        SesionActual.iniciar(new UsuarioRepository().buscarPorNombreUsuario("admin").orElseThrow());
    }

    @Test
    void empleadoNoPuedeRegistrarMerma() {
        com.nexora.model.Usuario empleado = new com.nexora.model.Usuario();
        empleado.setId(999);
        empleado.setRol(com.nexora.model.RolUsuario.EMPLEADO);
        empleado.setActivo(true);
        SesionActual.iniciar(empleado);
        assertThrows(SecurityException.class,
                () -> new MermaService().registrarRetiro(1, 1, "Producto vencido"));
    }
}
