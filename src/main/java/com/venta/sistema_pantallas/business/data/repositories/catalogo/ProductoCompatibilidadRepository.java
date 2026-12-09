package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidad;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidadId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoCompatibilidadRepository extends
        JpaRepository<ProductoCompatibilidad,ProductoCompatibilidadId> {

}
