package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import java.time.LocalDateTime;

public record BitacoraResponseDto(
        Long idBitacora, Long idUsuario, String modulo, String accion,
        String valorAnterior, String valorNuevo, String motivo,
        LocalDateTime fechaEvento
) {}