CREATE DATABASE IF NOT EXISTS dinopark_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE dinopark_db;

-- Si ya tenías una versión anterior de la tabla sin las columnas específicas,
-- descomenta la siguiente línea antes de ejecutar:
-- DROP TABLE IF EXISTS especie_dinosaurio;

CREATE TABLE IF NOT EXISTS especie_dinosaurio (
                                                  id INT AUTO_INCREMENT PRIMARY KEY,
                                                  tipo VARCHAR(20) NOT NULL,                 -- 'Carnivoro' o 'Herbivoro'
    nombre_especie VARCHAR(100) NOT NULL,
    periodo VARCHAR(20) NOT NULL,              -- 'Triásico', 'Jurásico' o 'Cretácico'
    peso FLOAT NOT NULL,
    nivel_peligrosidad INT NULL,               -- Solo EspecieCarnivoro (1 a 10)
    tipo_planta_preferida VARCHAR(100) NULL    -- Solo EspecieHerbivoro
    );

INSERT INTO especie_dinosaurio
(tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida)
VALUES
    ('Carnivoro', 'Tyrannosaurus Rex', 'Cretácico', 8000.0,  10,   NULL),
    ('Carnivoro', 'Velociraptor',      'Cretácico', 15.5,    8,    NULL),
    ('Herbivoro', 'Brachiosaurus',     'Jurásico',  35000.0, NULL, 'Coníferas'),
    ('Herbivoro', 'Triceratops',       'Cretácico', 9000.0,  NULL, 'Helechos');