package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IniciarAuditoriaRequestDto(
        @NotNull(message = "El usuario es obligatorio") Long idUsuario,   // TODO: usuario autenticado
        @Size(max = 250) String observacion
) {}