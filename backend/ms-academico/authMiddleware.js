const USUARIOS_URL =
    process.env.USUARIOS_URL || "http://127.0.0.1:3001";

// Comprobar que el usuario esté autenticado
async function autenticar(req, res, next) {

    const autorizacion = req.headers.authorization;

    if (!autorizacion ||
        !autorizacion.startsWith("Bearer ")) {

        return res.status(401).json({
            mensaje: "Token de autenticación requerido"
        });
    }

    try {
        // Consultar al microservicio Usuarios
        const respuesta = await fetch(
            `${USUARIOS_URL}/auth/me`,
            {
                headers: {
                    Authorization: autorizacion
                },
                signal: AbortSignal.timeout(3000)
            }
        );

        if (respuesta.status === 401) {
            return res.status(401).json({
                mensaje: "Sesión inválida o vencida"
            });
        }

        if (!respuesta.ok) {
            return res.status(503).json({
                mensaje: "No se pudo validar la sesión"
            });
        }

        const datos = await respuesta.json();

        if (!datos.usuario ||
            !["Estudiante", "Docente", "UTP"]
                .includes(datos.usuario.rol)) {

            return res.status(401).json({
                mensaje: "Usuario no válido"
            });
        }

        // Guardar los datos del usuario autenticado
        req.usuario = datos.usuario;

        next();

    } catch (error) {
        return res.status(503).json({
            mensaje: "Servicio de autenticación no disponible"
        });
    }
}

// Comprobar los permisos según el rol
function autorizar(...rolesPermitidos) {

    return (req, res, next) => {

        if (!req.usuario) {
            return res.status(401).json({
                mensaje: "Autenticación requerida"
            });
        }

        if (!rolesPermitidos.includes(req.usuario.rol)) {
            return res.status(403).json({
                mensaje: "No tienes permiso para esta operación"
            });
        }

        next();
    };
}

module.exports = {
    autenticar,
    autorizar
};