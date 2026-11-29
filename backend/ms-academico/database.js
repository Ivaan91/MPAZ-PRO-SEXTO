const Database = require("better-sqlite3");
const path = require("path");

// Crear o abrir la base de datos
const rutaBD = path.join(__dirname, "academico.db");
const db = new Database(rutaBD);

// Activar las claves foráneas
db.pragma("foreign_keys = ON");

// Crear las diez tablas académicas
db.exec(`

    -- 1. ASIGNATURA
    CREATE TABLE IF NOT EXISTS ASIGNATURA (
        id_asignatura INTEGER PRIMARY KEY AUTOINCREMENT,
        nombre TEXT NOT NULL UNIQUE
    );

    -- 2. UNIDAD
    CREATE TABLE IF NOT EXISTS UNIDAD (
        id_unidad INTEGER PRIMARY KEY AUTOINCREMENT,
        id_asignatura INTEGER NOT NULL,
        titulo TEXT NOT NULL,
        descripcion TEXT,
        estado TEXT NOT NULL DEFAULT 'BORRADOR',
        version INTEGER NOT NULL DEFAULT 1
            CHECK (version >= 1),

        FOREIGN KEY (id_asignatura)
            REFERENCES ASIGNATURA(id_asignatura)
    );

    -- 3. OBJETIVO DE APRENDIZAJE
    CREATE TABLE IF NOT EXISTS OBJETIVO_APRENDIZAJE (
        id_oa INTEGER PRIMARY KEY AUTOINCREMENT,
        id_asignatura INTEGER NOT NULL,
        codigo_oficial TEXT NOT NULL UNIQUE,
        descripcion TEXT NOT NULL,
        eje_curricular TEXT,

        FOREIGN KEY (id_asignatura)
            REFERENCES ASIGNATURA(id_asignatura)
    );

    -- 4. RELACION UNIDAD - OA
    CREATE TABLE IF NOT EXISTS UNIDAD_OA (
        id_unidad_oa INTEGER PRIMARY KEY AUTOINCREMENT,
        id_unidad INTEGER NOT NULL,
        id_oa INTEGER NOT NULL,

        UNIQUE (id_unidad, id_oa),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad),

        FOREIGN KEY (id_oa)
            REFERENCES OBJETIVO_APRENDIZAJE(id_oa)
    );

    -- 5. CONTENIDO
    CREATE TABLE IF NOT EXISTS CONTENIDO (
        id_contenido INTEGER PRIMARY KEY AUTOINCREMENT,
        id_unidad_oa INTEGER NOT NULL,
        id_docente INTEGER NOT NULL,
        titulo TEXT NOT NULL,
        explicacion TEXT NOT NULL,
        ejemplo TEXT,
        idea_clave TEXT,
        recurso_visual TEXT,
        audio_apoyo TEXT,
        origen TEXT NOT NULL,
        estado TEXT NOT NULL DEFAULT 'BORRADOR',

        FOREIGN KEY (id_unidad_oa)
            REFERENCES UNIDAD_OA(id_unidad_oa)
    );

    -- 6. ACTIVIDAD
    CREATE TABLE IF NOT EXISTS ACTIVIDAD (
        id_actividad INTEGER PRIMARY KEY AUTOINCREMENT,
        id_unidad INTEGER NOT NULL,
        id_docente INTEGER NOT NULL,
        titulo TEXT NOT NULL,
        tipo TEXT NOT NULL,
        instrucciones TEXT NOT NULL,
        max_intentos INTEGER NOT NULL DEFAULT 3
            CHECK (max_intentos >= 1),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    );

    -- 7. PREGUNTA
    CREATE TABLE IF NOT EXISTS PREGUNTA (
        id_pregunta INTEGER PRIMARY KEY AUTOINCREMENT,
        id_actividad INTEGER NOT NULL,
        id_unidad_oa INTEGER NOT NULL,
        enunciado TEXT NOT NULL,
        dificultad TEXT NOT NULL,
        orden INTEGER NOT NULL,

        FOREIGN KEY (id_actividad)
            REFERENCES ACTIVIDAD(id_actividad),

        FOREIGN KEY (id_unidad_oa)
            REFERENCES UNIDAD_OA(id_unidad_oa)
    );

    -- 8. ALTERNATIVA
    CREATE TABLE IF NOT EXISTS ALTERNATIVA (
        id_alternativa INTEGER PRIMARY KEY AUTOINCREMENT,
        id_pregunta INTEGER NOT NULL,
        texto TEXT NOT NULL,
        es_correcta INTEGER NOT NULL
            CHECK (es_correcta IN (0, 1)),
        orden INTEGER NOT NULL,

        FOREIGN KEY (id_pregunta)
            REFERENCES PREGUNTA(id_pregunta)
    );

    -- 9. REVISION UTP
    CREATE TABLE IF NOT EXISTS REVISION_UTP (
        id_revision INTEGER PRIMARY KEY AUTOINCREMENT,
        id_unidad INTEGER NOT NULL,
        id_utp INTEGER NOT NULL,
        version_unidad INTEGER NOT NULL,
        resultado TEXT NOT NULL,
        observacion TEXT,
        fecha_revision TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    );

    -- 10. ASIGNACION DE UNIDAD
    CREATE TABLE IF NOT EXISTS ASIGNACION_UNIDAD (
        id_asignacion INTEGER PRIMARY KEY AUTOINCREMENT,
        id_unidad INTEGER NOT NULL,
        id_docente INTEGER NOT NULL,
        id_estudiante INTEGER NOT NULL,
        fecha_asignacion TEXT NOT NULL
            DEFAULT CURRENT_TIMESTAMP,

        UNIQUE (id_unidad, id_estudiante),

        FOREIGN KEY (id_unidad)
            REFERENCES UNIDAD(id_unidad)
    );

`);

 // Migración: identificar al docente responsable de cada unidad
const columnasUnidad = db.prepare(
    "PRAGMA table_info(UNIDAD)"
).all();

const tieneDocente = columnasUnidad.some(
    columna => columna.name === "id_docente"
);

if (!tieneDocente) {
    db.exec(`
        ALTER TABLE UNIDAD
        ADD COLUMN id_docente INTEGER
    `);

    console.log("Columna id_docente incorporada a UNIDAD");
}

const actualizarOAOficial = db.prepare(`
    UPDATE OBJETIVO_APRENDIZAJE
    SET
        descripcion = ?,
        eje_curricular = ?
    WHERE codigo_oficial = ?
      AND descripcion = ?
`);

actualizarOAOficial.run(
    "Demostrar, mediante la investigación experimental, los cambios de estado de la materia, como fusión, evaporación, ebullición, condensación, solidificación y sublimación.",
    "Ciencias Físicas y Químicas",
    "CN06 OA 13",
    "Descripción provisional del OA para pruebas"
);

// Comprobar las tablas creadas
const tablas = db.prepare(`
    SELECT name
    FROM sqlite_master
    WHERE type = 'table'
      AND name NOT LIKE 'sqlite_%'
    ORDER BY name
`).all();

console.log("Base de datos Academica inicializada");
console.table(tablas);

module.exports = db;
