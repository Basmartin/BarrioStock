-- Ejecutar en un esquema vacío de práctica. Sin datos de negocio predefinidos.
CREATE TABLE entidad (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    dato VARCHAR(255) NOT NULL
);
CREATE TABLE tipo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL UNIQUE
);
CREATE TABLE estado (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(255) NOT NULL UNIQUE,
    orden INT NOT NULL UNIQUE
);
CREATE TABLE producto (
    codigo VARCHAR(255) PRIMARY KEY,
    tipo_id BIGINT NOT NULL,
    entidad_id BIGINT NOT NULL,
    estado_id BIGINT NOT NULL,
    FOREIGN KEY (tipo_id) REFERENCES tipo(id),
    FOREIGN KEY (entidad_id) REFERENCES entidad(id),
    FOREIGN KEY (estado_id) REFERENCES estado(id)
);
