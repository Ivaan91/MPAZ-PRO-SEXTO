CREATE TABLE IF NOT EXISTS PROGRESO_UNIDAD (
        id_progreso INT AUTO_INCREMENT PRIMARY KEY,
        id_estudiante INT NOT NULL,
        id_unidad INT NOT NULL,
        fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_estudiante, id_unidad)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS PROGRESO_CONTENIDO (
        id_progreso_contenido INT AUTO_INCREMENT PRIMARY KEY,
        id_progreso INT NOT NULL,
        id_contenido INT NOT NULL,
        fecha_finalizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_progreso, id_contenido),

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS INTENTO_ACTIVIDAD (
        id_intento INT AUTO_INCREMENT PRIMARY KEY,
        id_progreso INT NOT NULL,
        id_actividad INT NOT NULL,
        numero_intento INT NOT NULL
            CHECK (numero_intento >= 1),

        total_preguntas INT NOT NULL
            CHECK (total_preguntas > 0),

        respuestas_correctas INT NOT NULL
            CHECK (respuestas_correctas >= 0),

        porcentaje DOUBLE NOT NULL
            CHECK (porcentaje >= 0 AND porcentaje <= 100),

        fecha_intento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        CHECK (respuestas_correctas <= total_preguntas),

        UNIQUE (
            id_progreso,
            id_actividad,
            numero_intento
        ),

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS RESPUESTA (
        id_respuesta INT AUTO_INCREMENT PRIMARY KEY,
        id_intento INT NOT NULL,
        id_pregunta INT NOT NULL,
        id_alternativa INT NOT NULL,

        es_correcta INT NOT NULL
            CHECK (es_correcta IN (0, 1)),

        UNIQUE (id_intento, id_pregunta),

        FOREIGN KEY (id_intento)
            REFERENCES INTENTO_ACTIVIDAD(id_intento)
            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS INFORME_PEDAGOGICO (
        id_informe INT AUTO_INCREMENT PRIMARY KEY,
        id_progreso INT NOT NULL UNIQUE,
        id_docente INT,

        rendimiento DOUBLE NOT NULL DEFAULT 0
            CHECK (rendimiento >= 0 AND rendimiento <= 100),

        fortalezas TEXT,
        aspectos_refuerzo TEXT,

        estado VARCHAR(40) NOT NULL DEFAULT 'PENDIENTE'
            CHECK (estado IN ('PENDIENTE', 'VALIDADO')),

        fecha_generacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        fecha_validacion DATETIME,

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
