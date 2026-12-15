package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record RegistrarConteoRequestDto(
        @NotEmpty(message = "Debe enviar al menos un conteo")
        @Valid
        List<ConteoItemRequestDto> conteos
) {}
