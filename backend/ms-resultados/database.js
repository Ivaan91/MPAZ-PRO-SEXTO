
const Database = require("better-sqlite3");
const path = require("path");

// Base de datos independiente del microservicio
const rutaBD = path.join(__dirname, "resultados.db");

const db = new Database(rutaBD);

// Activar integridad referencial
db.pragma("foreign_keys = ON");

// Mejorar el manejo de escrituras concurrentes
db.pragma("journal_mode = WAL");

// Crear tablas del microservicio
db.exec(`

    CREATE TABLE IF NOT EXISTS PROGRESO_UNIDAD (
        id_progreso INTEGER PRIMARY KEY AUTOINCREMENT,
        id_estudiante INTEGER NOT NULL,
        id_unidad INTEGER NOT NULL,
        fecha_actualizacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_estudiante, id_unidad)
    );

    CREATE TABLE IF NOT EXISTS PROGRESO_CONTENIDO (
        id_progreso_contenido INTEGER PRIMARY KEY AUTOINCREMENT,
        id_progreso INTEGER NOT NULL,
        id_contenido INTEGER NOT NULL,
        fecha_finalizacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_progreso, id_contenido),

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS INTENTO_ACTIVIDAD (
        id_intento INTEGER PRIMARY KEY AUTOINCREMENT,
        id_progreso INTEGER NOT NULL,
        id_actividad INTEGER NOT NULL,
        numero_intento INTEGER NOT NULL
            CHECK (numero_intento >= 1),

        total_preguntas INTEGER NOT NULL
            CHECK (total_preguntas > 0),

        respuestas_correctas INTEGER NOT NULL
            CHECK (respuestas_correctas >= 0),

        porcentaje REAL NOT NULL
            CHECK (porcentaje >= 0 AND porcentaje <= 100),

        fecha_intento TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        CHECK (respuestas_correctas <= total_preguntas),

        UNIQUE (
            id_progreso,
            id_actividad,
            numero_intento
        ),

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS RESPUESTA (
        id_respuesta INTEGER PRIMARY KEY AUTOINCREMENT,
        id_intento INTEGER NOT NULL,
        id_pregunta INTEGER NOT NULL,
        id_alternativa INTEGER NOT NULL,

        es_correcta INTEGER NOT NULL
            CHECK (es_correcta IN (0, 1)),

        UNIQUE (id_intento, id_pregunta),

        FOREIGN KEY (id_intento)
            REFERENCES INTENTO_ACTIVIDAD(id_intento)
            ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS INFORME_PEDAGOGICO (
        id_informe INTEGER PRIMARY KEY AUTOINCREMENT,
        id_progreso INTEGER NOT NULL UNIQUE,
        id_docente INTEGER,

        rendimiento REAL NOT NULL DEFAULT 0
            CHECK (rendimiento >= 0 AND rendimiento <= 100),

        fortalezas TEXT,
        aspectos_refuerzo TEXT,

        estado TEXT NOT NULL DEFAULT 'PENDIENTE'
            CHECK (estado IN ('PENDIENTE', 'VALIDADO')),

        fecha_generacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        fecha_validacion TEXT,

        FOREIGN KEY (id_progreso)
            REFERENCES PROGRESO_UNIDAD(id_progreso)
            ON DELETE CASCADE
    );

`);

// Mostrar las tablas creadas
const tablas = db.prepare(`
    SELECT name
    FROM sqlite_master
    WHERE type = 'table'
      AND name NOT LIKE 'sqlite_%'
    ORDER BY name
`).all();

console.log("Base de datos de Resultados inicializada");
console.table(tablas);

module.exports = db;
