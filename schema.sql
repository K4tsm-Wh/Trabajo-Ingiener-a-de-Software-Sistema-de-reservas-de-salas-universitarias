-- Script DDL para PostgreSQL
-- Módulo de Sistema de Reservas de Salas Universitarias (Grupo 1)

-- Eliminar tablas existentes si aplica para asegurar recreación limpia
DROP TABLE IF EXISTS reservas CASCADE;
DROP TABLE IF EXISTS salas CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;

-- 1. Tabla de Usuarios
CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(50) NOT NULL CONSTRAINT chk_rol CHECK (rol IN ('ESTUDIANTE', 'DOCENTE', 'ADMINISTRADOR'))
);

-- 2. Tabla de Salas
CREATE TABLE salas (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    tipo VARCHAR(255) NOT NULL,
    capacidad INTEGER NOT NULL CONSTRAINT chk_capacidad CHECK (capacidad > 0),
    ubicacion VARCHAR(255) NOT NULL
);

-- 3. Tabla de Reservas
CREATE TABLE reservas (
    id BIGSERIAL PRIMARY KEY,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    estado VARCHAR(50) NOT NULL DEFAULT 'PENDIENTE' CONSTRAINT chk_estado CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA', 'CANCELADA')),
    usuario_id BIGINT NOT NULL,
    sala_id BIGINT NOT NULL,
    
    -- Restricciones de integridad referencial
    CONSTRAINT fk_reserva_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_reserva_sala FOREIGN KEY (sala_id) REFERENCES salas(id) ON DELETE CASCADE,
    
    -- Restricción de consistencia horaria
    CONSTRAINT chk_rango_horas CHECK (hora_inicio < hora_fin)
);

-- Índices recomendados para optimizar el rendimiento de búsquedas de disponibilidad y solapamientos
CREATE INDEX idx_reservas_sala_fecha ON reservas(sala_id, fecha);
CREATE INDEX idx_usuarios_email ON usuarios(email);

-- Insertar datos semilla iniciales opcionales
INSERT INTO usuarios (nombre, email, password, rol) VALUES
('Admin Principal', 'admin@universidad.edu', 'admin123', 'ADMINISTRADOR'),
('Juan Estudiante', 'estudiante@universidad.edu', 'estudiante123', 'ESTUDIANTE'),
('Maria Docente', 'docente@universidad.edu', 'docente123', 'DOCENTE');

INSERT INTO salas (nombre, tipo, capacidad, ubicacion) VALUES
('Aula Magna', 'Conferencias', 120, 'Edificio Central, Piso 1'),
('Lab Computación', 'Laboratorio', 30, 'Edificio Tecnológico, Piso 2'),
('Sala de Reuniones', 'Reunión', 10, 'Biblioteca, Piso 3');
