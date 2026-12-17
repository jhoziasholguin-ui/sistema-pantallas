package com.venta.sistema_pantallas.config;

import org.hibernate.dialect.DatabaseVersion;
import org.hibernate.dialect.MariaDBDialect;

/**
 * Dialecto adaptado para MariaDB 10.4 (XAMPP) en Hibernate 7:
 * - Desactiva ALTER TABLE IF EXISTS (agregado recién en MariaDB 10.5.2).
 * - Desactiva INSERT/UPDATE ... RETURNING (agregado en MariaDB 10.5.0).
 * - Mantiene bloqueo pesimista estándar SELECT ... FOR UPDATE sin alias 'OF <tabla>'.
 */
public class MariaDB104Dialect extends MariaDBDialect {

    public MariaDB104Dialect() {
        super(DatabaseVersion.make(10, 4, 32));
    }

    @Override
    public boolean supportsIfExistsAfterAlterTable() {
        return false;
    }

    @Override
    public boolean supportsInsertReturning() {
        return false;
    }

    @Override
    public boolean supportsUpdateReturning() {
        return false;
    }

    @Override
    protected boolean supportsAliasLocks() {
        return false;
    }
}
