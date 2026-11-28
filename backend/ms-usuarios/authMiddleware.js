const jwt = require("jsonwebtoken");
const db = require("./database");

// Verificar que el usuario tenga una sesión válida
function autenticar(req, res, next) {

    const encabezado = req.headers.authorization;

    if (!encabezado || !encabezado.startsWith("Bearer ")) {
        return res.status(401).json({
            mensaje: "Token de autenticación requerido"
        });
    }

    const token = encabezado.substring(7).trim();

    try {
        // Verificar firma, emisor y vencimiento
        const datos = jwt.verify(
            token,
            process.env.JWT_SECRET,
            {
                algorithms: ["HS256"],
                issuer: "mpaz-pro"
            }
        );

        // Verificar que el usuario siga activo
        const usuario = db.prepare(`
            SELECT
                u.id_usuario,
                u.nombre,
                r.nombre AS rol
            FROM USUARIO u
            INNER JOIN ROL r
                ON u.id_rol = r.id_rol
            WHERE u.id_usuario = ?
              AND u.activo = 1
        `).get(datos.sub);

        if (!usuario) {
            return res.status(401).json({
                mensaje: "Usuario no autorizado"
            });
        }

        // Guardar el usuario autenticado
        req.usuario = {
            id: usuario.id_usuario,
            nombre: usuario.nombre,
            rol: usuario.rol
        };

        next();

    } catch (error) {
        return res.status(401).json({
            mensaje: "Token inválido o vencido"
        });
    }
}

// Verificar que el usuario tenga el rol permitido
function autorizar(...rolesPermitidos) {

    return (req, res, next) => {

        if (!req.usuario) {
            return res.status(401).json({
                mensaje: "Autenticación requerida"
            });
        }

        if (!rolesPermitidos.includes(req.usuario.rol)) {
            return res.status(403).json({
                mensaje: "No tienes permisos para acceder"
            });
        }

        next();
    };
}

module.exports = {
    autenticar,
    autorizar
};