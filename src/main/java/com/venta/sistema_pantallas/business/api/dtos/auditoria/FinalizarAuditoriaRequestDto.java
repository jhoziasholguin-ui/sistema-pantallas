package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import jakarta.validation.constraints.NotNull;

public record FinalizarAuditoriaRequestDto(
        @NotNull Long idUsuario,
        boolean esAdministrador     // TODO: salir del rol del usuario autenticado
) {}
