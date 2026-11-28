const Database = require("better-sqlite3");
const path = require("path");

// Ruta donde se guardará la base de datos
const rutaBD = path.join(__dirname, "usuarios.db");

// Crear o abrir la base de datos SQLite
const db = new Database(rutaBD);

// Habilitar las claves foráneas
db.pragma("foreign_keys = ON");

// Crear las tablas de nuestro MER
db.exec(`
    CREATE TABLE IF NOT EXISTS ROL (
        id_rol INTEGER PRIMARY KEY AUTOINCREMENT,
        nombre TEXT NOT NULL UNIQUE
    );

    CREATE TABLE IF NOT EXISTS USUARIO (
        id_usuario INTEGER PRIMARY KEY AUTOINCREMENT,
        id_rol INTEGER NOT NULL,
        nombre TEXT NOT NULL,
        nombre_usuario TEXT NOT NULL UNIQUE,
        contrasena_hash TEXT NOT NULL,
        curso_ficticio TEXT,
        activo INTEGER NOT NULL DEFAULT 1
            CHECK (activo IN (0, 1)),

        FOREIGN KEY (id_rol)
            REFERENCES ROL(id_rol)
    );
`);

console.log("Base de datos SQLite inicializada correctamente");

module.exports = db;
