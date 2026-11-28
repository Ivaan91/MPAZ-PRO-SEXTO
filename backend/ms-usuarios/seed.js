const db = require("./database");
const bcrypt = require("bcryptjs");

// Roles de nuestra aplicación
const roles = ["Estudiante", "Docente", "UTP"];

// Usuarios ficticios del proyecto Android
const usuarios = [
    {
        nombre: "Sofía Contreras",
        usuario: "sofia",
        clave: "sofia123",
        rol: "Estudiante",
        curso: "6.º A"
    },
    {
        nombre: "Javier Muñoz",
        usuario: "javier",
        clave: "javier123",
        rol: "Docente",
        curso: null
    },
    {
        nombre: "Andrea Vidal",
        usuario: "andrea",
        clave: "andrea123",
        rol: "UTP",
        curso: null
    }
];

// Consultas SQL
const insertarRol = db.prepare(`
    INSERT OR IGNORE INTO ROL (nombre)
    VALUES (?)
`);

const buscarRol = db.prepare(`
    SELECT id_rol FROM ROL WHERE nombre = ?
`);

const insertarUsuario = db.prepare(`
    INSERT OR IGNORE INTO USUARIO
    (id_rol, nombre, nombre_usuario,
     contrasena_hash, curso_ficticio, activo)
    VALUES (?, ?, ?, ?, ?, 1)
`);

// Insertar los datos iniciales
const cargarDatos = db.transaction(() => {

    for (const rol of roles) {
        insertarRol.run(rol);
    }

    for (const usuario of usuarios) {

        const rol = buscarRol.get(usuario.rol);

        const hash = bcrypt.hashSync(
            usuario.clave, 10
        );

        insertarUsuario.run(
            rol.id_rol,
            usuario.nombre,
            usuario.usuario,
            hash,
            usuario.curso
        );
    }
});

cargarDatos();

// Mostrar los usuarios registrados
const resultado = db.prepare(`
    SELECT
        u.id_usuario,
        u.nombre,
        u.nombre_usuario,
        r.nombre AS rol
    FROM USUARIO u
    JOIN ROL r ON u.id_rol = r.id_rol
`).all();

console.table(resultado);

db.close();
