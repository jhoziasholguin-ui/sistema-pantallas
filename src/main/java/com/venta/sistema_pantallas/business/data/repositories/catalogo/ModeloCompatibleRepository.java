package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ModeloCompatible;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModeloCompatibleRepository
        extends JpaRepository<ModeloCompatible,Long> {

    boolean existsByNombreModeloIgnoreCase(String nombreModelo);
}
