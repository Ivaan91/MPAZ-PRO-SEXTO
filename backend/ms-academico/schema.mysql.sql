CREATE TABLE IF NOT EXISTS ASIGNATURA (
        id_asignatura INT AUTO_INCREMENT PRIMARY KEY,
        nombre VARCHAR(191) NOT NULL UNIQUE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS DOCENTE_ASIGNATURA (
        id_asignatura INT PRIMARY KEY,
        id_docente INT NOT NULL UNIQUE,
        FOREIGN KEY (id_asignatura) REFERENCES ASIGNATURA(id_asignatura)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS UNIDAD (
        id_unidad INT AUTO_INCREMENT PRIMARY KEY,
        id_docente INT,
        id_asignatura INT NOT NULL,
        titulo TEXT NOT NULL,
        descripcion TEXT,
        estado VARCHAR(40) NOT NULL DEFAULT 'BORRADOR',
        version INT NOT NULL DEFAULT 1
            CHECK (version >= 1),

        FOREIGN KEY (id_asignatura)
            REFERENCES ASIGNATURA(id_asignatura)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS OBJETIVO_APRENDIZAJE (
        id_oa INT AUTO_INCREMENT PRIMARY KEY,
        id_asignatura INT NOT NULL,
        codigo_oficial VARCHAR(191) NOT NULL UNIQUE,
        descripcion TEXT NOT NULL,
        eje_curricular TEXT,

        FOREIGN KEY (id_asignatura)
            REFERENCES ASIGNATURA(id_asignatura)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS UNIDAD_OA (
        id_unidad_oa INT AUTO_INCREMENT PRIMARY KEY,
        id_unidad INT NOT NULL,
        id_oa INT NOT NULL,

        UNIQUE (id_unidad, id_oa),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad),

        FOREIGN KEY (id_oa)
            REFERENCES OBJETIVO_APRENDIZAJE(id_oa)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS CONTENIDO (
        id_contenido INT AUTO_INCREMENT PRIMARY KEY,
        id_unidad_oa INT NOT NULL,
        id_docente INT NOT NULL,
        titulo TEXT NOT NULL,
        explicacion TEXT NOT NULL,
        ejemplo TEXT,
        idea_clave TEXT,
        recurso_visual TEXT,
        audio_apoyo TEXT,
        origen TEXT NOT NULL,
        estado VARCHAR(40) NOT NULL DEFAULT 'BORRADOR',

        FOREIGN KEY (id_unidad_oa)
            REFERENCES UNIDAD_OA(id_unidad_oa)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ACTIVIDAD (
        id_actividad INT AUTO_INCREMENT PRIMARY KEY,
        id_unidad INT NOT NULL,
        id_docente INT NOT NULL,
        titulo TEXT NOT NULL,
        tipo TEXT NOT NULL,
        instrucciones TEXT NOT NULL,
        max_intentos INT NOT NULL DEFAULT 3
            CHECK (max_intentos >= 1),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS PREGUNTA (
        id_pregunta INT AUTO_INCREMENT PRIMARY KEY,
        id_actividad INT NOT NULL,
        id_unidad_oa INT NOT NULL,
        enunciado TEXT NOT NULL,
        dificultad TEXT NOT NULL,
        orden INT NOT NULL,

        FOREIGN KEY (id_actividad)
            REFERENCES ACTIVIDAD(id_actividad),

        FOREIGN KEY (id_unidad_oa)
            REFERENCES UNIDAD_OA(id_unidad_oa)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ALTERNATIVA (
        id_alternativa INT AUTO_INCREMENT PRIMARY KEY,
        id_pregunta INT NOT NULL,
        texto TEXT NOT NULL,
        es_correcta INT NOT NULL
            CHECK (es_correcta IN (0, 1)),
        orden INT NOT NULL,

        FOREIGN KEY (id_pregunta)
            REFERENCES PREGUNTA(id_pregunta)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS REVISION_UTP (
        id_revision INT AUTO_INCREMENT PRIMARY KEY,
        id_unidad INT NOT NULL,
        id_utp INT NOT NULL,
        version_unidad INT NOT NULL,
        resultado TEXT NOT NULL,
        observacion TEXT,
        fecha_revision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ASIGNACION_UNIDAD (
        id_asignacion INT AUTO_INCREMENT PRIMARY KEY,
        id_unidad INT NOT NULL,
        id_docente INT NOT NULL,
        id_estudiante INT NOT NULL,
        fecha_asignacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_unidad, id_estudiante),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
