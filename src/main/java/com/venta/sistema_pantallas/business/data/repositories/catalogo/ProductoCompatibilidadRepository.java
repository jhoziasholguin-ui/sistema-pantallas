package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidad;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidadId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductoCompatibilidadRepository extends
        JpaRepository<ProductoCompatibilidad,ProductoCompatibilidadId> {
    @Query("""
           select pc from ProductoCompatibilidad pc
           join fetch pc.producto
           join fetch pc.modelo
           where pc.producto.idProducto = :idProducto
           """)
    List<ProductoCompatibilidad> buscarPorProducto(@Param("idProducto") Long idProducto);

    @Query("""
           select pc from ProductoCompatibilidad pc
           join fetch pc.modelo
           where pc.producto.idProducto in :ids
           """)
    List<ProductoCompatibilidad> buscarPorProductos(@Param("ids") Collection<Long> ids);

    void deleteByProductoIdProducto(Long idProducto);
}
