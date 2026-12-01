CREATE DATABASE IF NOT EXISTS dinopark_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE dinopark_db;

CREATE TABLE especie_dinosaurio (
                                    id VARCHAR(20) PRIMARY KEY,                -- Código ingresado por el usuario (Ej: DIN-C01)
                                    tipo VARCHAR(20) NOT NULL,                 -- 'Carnivoro' o 'Herbivoro'
                                    nombre_especie VARCHAR(100) NOT NULL,
                                    periodo VARCHAR(20) NOT NULL,              -- 'Triásico', 'Jurásico' o 'Cretácico'
                                    peso FLOAT NOT NULL,
                                    nivel_peligrosidad INT NULL,               -- Solo EspecieCarnivoro (1 a 10)
                                    tipo_planta_preferida VARCHAR(100) NULL    -- Solo EspecieHerbivoro
);

INSERT INTO especie_dinosaurio
(id, tipo, nombre_especie, periodo, peso, nivel_peligrosidad, tipo_planta_preferida)
VALUES
    ('DIN-C01', 'Carnivoro', 'Tyrannosaurus Rex', 'Cretácico', 8000.0,  10,   NULL),
    ('DIN-C02', 'Carnivoro', 'Velociraptor',      'Cretácico', 15.5,    8,    NULL),
    ('DIN-H01', 'Herbivoro', 'Brachiosaurus',     'Jurásico',  35000.0, NULL, 'Coníferas'),
    ('DIN-H02', 'Herbivoro', 'Triceratops',       'Cretácico', 9000.0,  NULL, 'Helechos');