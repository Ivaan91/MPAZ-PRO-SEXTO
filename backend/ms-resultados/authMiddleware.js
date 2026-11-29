
const USUARIOS_URL =
    process.env.USUARIOS_URL || "http://127.0.0.1:3001";

// Validar el token mediante el microservicio de Usuarios
async function autenticar(req, res, next) {

    const autorizacion = req.headers.authorization;

    if (!autorizacion || !autorizacion.startsWith("Bearer ")) {
        return res.status(401).json({
            mensaje: "Token de autenticacion requerido"
        });
    }

    try {

        const respuesta = await fetch(
            `${USUARIOS_URL}/auth/me`,
            {
                method: "GET",
                headers: {
                    Authorization: autorizacion
                },
                signal: AbortSignal.timeout(5000)
            }
        );

        if (!respuesta.ok) {

            if (respuesta.status >= 500) {
                return res.status(503).json({
                    mensaje: "Servicio de Usuarios no disponible"
                });
            }

            return res.status(401).json({
                mensaje: "Sesion invalida o expirada"
            });
        }

        const datos = await respuesta.json();

        if (!datos.usuario || !datos.usuario.id || !datos.usuario.rol) {
            return res.status(401).json({
                mensaje: "Usuario no valido"
            });
        }

        req.usuario = datos.usuario;

        next();

    } catch (error) {

        console.error(
            "Error al validar la sesion:",
            error.message
        );

        return res.status(503).json({
            mensaje: "No se pudo conectar con Usuarios"
        });
    }
}

// Restringir endpoints segun los roles permitidos
function autorizar(...rolesPermitidos) {

    return (req, res, next) => {

        if (!req.usuario) {
            return res.status(401).json({
                mensaje: "Usuario no autenticado"
            });
        }

        if (!rolesPermitidos.includes(req.usuario.rol)) {
            return res.status(403).json({
                mensaje: "No tienes permisos para esta operacion"
            });
        }

        next();
    };
}

module.exports = {
    autenticar,
    autorizar
};
