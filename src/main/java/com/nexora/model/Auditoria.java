package com.nexora.model;

import java.time.LocalDateTime;

public class Auditoria {
    private Integer id;
    private Integer idUsuario;
    private String accion;
    private String entidad;
    private Integer entidadId;
    private String detalle;
    private LocalDateTime fecha;

    public Auditoria() {}

    public Auditoria(Integer idUsuario, String accion, String entidad, Integer entidadId, String detalle) {
        this.idUsuario = idUsuario;
        this.accion = accion;
        this.entidad = entidad;
        this.entidadId = entidadId;
        this.detalle = detalle;
        this.fecha = LocalDateTime.now();
    }

    public Integer getId() { return id; }
    public Integer getIdUsuario() { return idUsuario; }
    public String getAccion() { return accion; }
    public String getEntidad() { return entidad; }
    public Integer getEntidadId() { return entidadId; }
    public String getDetalle() { return detalle; }
    public LocalDateTime getFecha() { return fecha; }
}
