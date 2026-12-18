CREATE TABLE proveedor (
    identificador VARCHAR(255) PRIMARY KEY CHECK (CHAR_LENGTH(TRIM(identificador)) > 0),
    nombre VARCHAR(255) NOT NULL CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    telefono VARCHAR(255) NOT NULL,
    correo VARCHAR(255) NOT NULL,
    CONSTRAINT proveedor_telefono_formato CHECK (REGEXP_LIKE(telefono, '^[+]?[0-9]([ -]?[0-9]){5,14}$', 'c')),
    CONSTRAINT proveedor_correo_formato CHECK (REGEXP_LIKE(correo, '^[A-Za-z0-9_%+-]+([.][A-Za-z0-9_%+-]+)*@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*[.][A-Za-z]{2,63}$', 'c'))
);

CREATE TABLE producto (
    codigo VARCHAR(7) PRIMARY KEY CHECK (REGEXP_LIKE(codigo, '^PR-[0-9]{4}$', 'c')),
    nombre VARCHAR(255) NOT NULL CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    precio_compra DECIMAL(19,2) NOT NULL CHECK (precio_compra > 0),
    stock INT NOT NULL CHECK (stock >= 0),
    estado VARCHAR(10) NOT NULL DEFAULT 'REGISTRADO' CHECK (estado IN ('REGISTRADO','ACTIVO','RETIRADO')),
    proveedor_id VARCHAR(255) NOT NULL,
    fecha_vencimiento DATE,
    temperatura DECIMAL(19,2),
    tipo_envase VARCHAR(255),
    meses_conservacion INT,
    FOREIGN KEY (proveedor_id) REFERENCES proveedor(identificador),
    CONSTRAINT atributos_tipo CHECK (
        (fecha_vencimiento IS NOT NULL AND temperatura IS NOT NULL AND temperatura >= -273.15
         AND tipo_envase IS NULL AND meses_conservacion IS NULL)
        OR
        (fecha_vencimiento IS NULL AND temperatura IS NULL AND tipo_envase IS NOT NULL
         AND CHAR_LENGTH(TRIM(tipo_envase)) > 0 AND meses_conservacion IS NOT NULL AND meses_conservacion > 0)
    )
);
