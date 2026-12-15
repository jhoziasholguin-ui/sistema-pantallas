package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConteoItemRequestDto(
        @NotNull Long idDetalle,
        @NotNull @Min(value = 0, message = "La cantidad no puede ser negativa") Integer cantidadFisica,
        @Size(max = 250) String motivo
) {}
