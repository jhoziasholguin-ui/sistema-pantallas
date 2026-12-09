package com.venta.sistema_pantallas.business.api.dtos.catalogo;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductoCompatibilidadRequestDto {
    @NotBlank(message = "El ID de modelo es obligatorio")
    @Positive(message = "El ID debe ser positivo")
    private Long idModelo;
}
