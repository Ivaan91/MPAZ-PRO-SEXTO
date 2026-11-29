const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

const USUARIOS_URL =
    process.env.USUARIOS_URL ||
    "http://127.0.0.1:3001";

function idValido(valor) {
    const numero = Number(valor);

    return Number.isSafeInteger(numero) &&
        numero > 0
        ? numero
        : null;
}

// Consultar estudiantes reales desde Usuarios
async function estudiantesActivos(autorizacion) {

    const respuesta = await fetch(
        `${USUARIOS_URL}/auth/estudiantes`,
        {
            headers: {
                Authorization: autorizacion
            },
            signal: AbortSignal.timeout(3000)
        }
    );

    if (!respuesta.ok) {
        const error = new Error(
            "No fue posible validar estudiantes"
        );

        error.estado =
            respuesta.status === 401 ||
            respuesta.status === 403
                ? respuesta.status
                : 503;

        throw error;
    }

    const datos = await respuesta.json();

    if (!Array.isArray(datos.estudiantes)) {
        throw new Error(
            "Respuesta de estudiantes inválida"
        );
    }

    return datos.estudiantes;
}

// Comprobar que una unidad pertenece al docente
function unidadPropia(idUnidad, idDocente) {

    const unidad = db.prepare(`
        SELECT
            id_unidad,
            id_docente,
            estado,
            titulo
        FROM UNIDAD
        WHERE id_unidad = ?
    `).get(idUnidad);

    if (!unidad) {
        return {
            codigo: 404,
            mensaje: "Unidad no encontrada"
        };
    }

    if (unidad.id_docente !== idDocente) {
        return {
            codigo: 403,
            mensaje: "La unidad no pertenece al docente"
        };
    }

    return { unidad };
}

// Obtener estudiantes disponibles
router.get(
    "/estudiantes",
    autenticar,
    autorizar("Docente"),
    async (req, res) => {

        try {
            const estudiantes = await estudiantesActivos(
                req.headers.authorization
            );

            return res.json({ estudiantes });

        } catch (error) {
            console.error(
                "Error al consultar estudiantes:",
                error
            );

            return res.status(
                error.estado || 503
            ).json({
                mensaje:
                    "No fue posible consultar estudiantes"
            });
        }
    }
);

// Consultar estudiantes asignados a una unidad
router.get(
    "/unidades/:id",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const idUnidad = idValido(req.params.id);

        if (!idUnidad) {
            return res.status(400).json({
                mensaje: "Unidad inválida"
            });
        }

        try {
            const comprobacion = unidadPropia(
                idUnidad,
                req.usuario.id
            );

            if (!comprobacion.unidad) {
                return res.status(
                    comprobacion.codigo
                ).json(comprobacion);
            }

            const asignados = db.prepare(`
                SELECT id_estudiante
                FROM ASIGNACION_UNIDAD
                WHERE id_unidad = ?
                ORDER BY id_estudiante
            `).all(idUnidad).map(
                registro => registro.id_estudiante
            );

            return res.json({
                id_unidad: idUnidad,
                asignados
            });

        } catch (error) {
            console.error(
                "Error al consultar asignaciones:",
                error
            );

            return res.status(500).json({
                mensaje: "Error al consultar asignaciones"
            });
        }
    }
);

// Asignar una unidad autorizada
router.post(
    "/unidades/:id",
    autenticar,
    autorizar("Docente"),
    async (req, res) => {

        const idUnidad = idValido(req.params.id);
        const idEstudiante = idValido(
            req.body?.id_estudiante
        );

        if (!idUnidad || !idEstudiante) {
            return res.status(400).json({
                mensaje: "Identificadores inválidos"
            });
        }

        try {
            const comprobacion = unidadPropia(
                idUnidad,
                req.usuario.id
            );

            if (!comprobacion.unidad) {
                return res.status(
                    comprobacion.codigo
                ).json(comprobacion);
            }

            if (
                comprobacion.unidad.estado !== "AUTORIZADA"
            ) {
                return res.status(409).json({
                    mensaje:
                        "Solo puedes asignar unidades autorizadas"
                });
            }

            const estudiantes = await estudiantesActivos(
                req.headers.authorization
            );

            const existe = estudiantes.some(
                estudiante =>
                    estudiante.id_estudiante === idEstudiante
            );

            if (!existe) {
                return res.status(422).json({
                    mensaje:
                        "El estudiante no está activo o no existe"
                });
            }

            const resultado = db.prepare(`
                INSERT OR IGNORE INTO ASIGNACION_UNIDAD (
                    id_unidad,
                    id_docente,
                    id_estudiante
                )
                VALUES (?, ?, ?)
            `).run(
                idUnidad,
                req.usuario.id,
                idEstudiante
            );

            return res.status(
                resultado.changes ? 201 : 200
            ).json({
                mensaje: resultado.changes
                    ? "Unidad asignada correctamente"
                    : "La asignación ya existe"
            });

        } catch (error) {
            console.error(
                "Error al asignar unidad:",
                error
            );

            return res.status(
                error.estado || 500
            ).json({
                mensaje: "Error al asignar unidad"
            });
        }
    }
);

// Quitar una asignación existente
router.delete(
    "/unidades/:id/estudiantes/:idEstudiante",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const idUnidad = idValido(req.params.id);
        const idEstudiante = idValido(
            req.params.idEstudiante
        );

        if (!idUnidad || !idEstudiante) {
            return res.status(400).json({
                mensaje: "Identificadores inválidos"
            });
        }

        try {
            const comprobacion = unidadPropia(
                idUnidad,
                req.usuario.id
            );

            if (!comprobacion.unidad) {
                return res.status(
                    comprobacion.codigo
                ).json(comprobacion);
            }

            const resultado = db.prepare(`
                DELETE FROM ASIGNACION_UNIDAD
                WHERE id_unidad = ?
                  AND id_estudiante = ?
                  AND id_docente = ?
            `).run(
                idUnidad,
                idEstudiante,
                req.usuario.id
            );

            if (!resultado.changes) {
                return res.status(404).json({
                    mensaje: "Asignación no encontrada"
                });
            }

            return res.json({
                mensaje:
                    "Asignación retirada correctamente"
            });

        } catch (error) {
            console.error(
                "Error al quitar asignación:",
                error
            );

            return res.status(500).json({
                mensaje: "Error al quitar asignación"
            });
        }
    }
);

module.exports = router;