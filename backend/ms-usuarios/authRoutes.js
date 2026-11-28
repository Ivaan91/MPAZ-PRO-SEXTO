const express = require("express");
const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const db = require("./database");

const router = express.Router();

// Ruta POST /auth/login
router.post("/login", (req, res) => {

    const { usuario, clave } = req.body || {};

    // Validar que lleguen los datos
    if (
        typeof usuario !== "string" ||
        typeof clave !== "string" ||
        !usuario.trim() ||
        !clave
    ) {
        return res.status(400).json({
            mensaje: "Usuario y contraseña son obligatorios"
        });
    }

    // Buscar al usuario y obtener su rol
    const resultado = db.prepare(`
        SELECT
            u.id_usuario,
            u.nombre,
            u.nombre_usuario,
            u.contrasena_hash,
            u.activo,
            r.nombre AS rol
        FROM USUARIO u
        INNER JOIN ROL r
            ON u.id_rol = r.id_rol
        WHERE u.nombre_usuario = ?
    `).get(usuario.trim());

    // Comprobar credenciales
    if (
        !resultado ||
        resultado.activo !== 1 ||
        !bcrypt.compareSync(
            clave,
            resultado.contrasena_hash
        )
    ) {
        return res.status(401).json({
            mensaje: "Credenciales incorrectas"
        });
    }

    // Crear token de autenticación
    const token = jwt.sign(
        {
            rol: resultado.rol
        },
        process.env.JWT_SECRET,
        {
            subject: String(resultado.id_usuario),
            expiresIn: "2h",
            issuer: "mpaz-pro"
        }
    );

    // Responder sin revelar la contraseña
    return res.json({
        mensaje: "Inicio de sesión exitoso",
        token,
        usuario: {
            id: resultado.id_usuario,
            nombre: resultado.nombre,
            rol: resultado.rol
        }
    });
});

module.exports = router;