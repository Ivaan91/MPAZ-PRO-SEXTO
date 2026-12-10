async function main() {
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
    },
    {
        nombre: "Camila Rojas (Demo)",
        usuario: "camila",
        clave: "camila123",
        rol: "Docente",
        curso: null
    },
    { nombre: "Valentina Soto", usuario: "valentina", clave: "valentina123", rol: "Docente", curso: null },
    { nombre: "Diego Herrera", usuario: "diego", clave: "diego123", rol: "Docente", curso: null }
];
// Consultas SQL
const insertarRol = db.prepare(`
    INSERT INTO ROL (nombre)
    VALUES (?) ON DUPLICATE KEY UPDATE id_rol = id_rol`);
const buscarRol = db.prepare(`
    SELECT id_rol FROM ROL WHERE nombre = ?
`);
const insertarUsuario = db.prepare(`
    INSERT INTO USUARIO
    (id_rol, nombre, nombre_usuario,
     contrasena_hash, curso_ficticio, activo)
    VALUES (?, ?, ?, ?, ?, 1) ON DUPLICATE KEY UPDATE id_usuario = id_usuario`);
// Insertar los datos iniciales
const cargarDatos = db.transaction(async () => {
    for (const rol of roles) {
        (await insertarRol.run(rol));
    }
    for (const usuario of usuarios) {
        const rol = (await buscarRol.get(usuario.rol));
        const hash = bcrypt.hashSync(usuario.clave, 10);
        (await insertarUsuario.run(rol.id_rol, usuario.nombre, usuario.usuario, hash, usuario.curso));
    }
});
(await cargarDatos());
// Mostrar los usuarios registrados
const resultado = (await db.prepare(`
    SELECT
        u.id_usuario,
        u.nombre,
        u.nombre_usuario,
        r.nombre AS rol
    FROM USUARIO u
    JOIN ROL r ON u.id_rol = r.id_rol
`).all());
console.table(resultado);
(await db.close());

}
main().catch(error => { console.error(error); process.exitCode = 1; }).finally(async () => { await require("./database").close(); });
