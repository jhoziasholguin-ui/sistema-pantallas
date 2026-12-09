package com.venta.sistema_pantallas.business.api.dtos.catalogo;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ModeloCompatibleRequestDto {

    @NotBlank(message = "El nombre del modelo es obligatorio")
    @Size(max = 60, message = "El nombre no puede superar los 60 caracteres")
    private String nombreModelo;
}
