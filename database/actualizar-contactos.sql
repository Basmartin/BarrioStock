-- Solo para bases previas. MySQL valida las filas actuales al agregar ambos CHECK.
USE barriostock_db;
ALTER TABLE proveedor
    ADD CONSTRAINT proveedor_telefono_formato CHECK (REGEXP_LIKE(telefono, '^[+]?[0-9]([ -]?[0-9]){5,14}$', 'c')),
    ADD CONSTRAINT proveedor_correo_formato CHECK (REGEXP_LIKE(correo, '^[A-Za-z0-9_%+-]+([.][A-Za-z0-9_%+-]+)*@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*[.][A-Za-z]{2,63}$', 'c'));
