
const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Crear un contenido educativo
router.post(
    "/",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const {
            id_unidad,
            id_oa,
            titulo,
            explicacion
        } = req.body || {};

        // Validar los datos recibidos
        if (
            !Number.isSafeInteger(id_unidad) ||
            id_unidad <= 0 ||
            !Number.isSafeInteger(id_oa) ||
            id_oa <= 0 ||
            typeof titulo !== "string" ||
            !titulo.trim() ||
            titulo.trim().length > 150 ||
            typeof explicacion !== "string" ||
            !explicacion.trim() ||
            explicacion.trim().length > 4000
        ) {
            return res.status(400).json({
                mensaje: "Datos del contenido no válidos"
            });
        }

        try {
            // Buscar la relación Unidad - OA
            const relacion = db.prepare(`
                SELECT
                    uo.id_unidad_oa,
                    u.estado AS estado_unidad,
                    u.id_docente AS id_docente_unidad
                FROM UNIDAD_OA uo
                JOIN UNIDAD u
                    ON u.id_unidad = uo.id_unidad
                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa
                WHERE uo.id_unidad = ?
                  AND uo.id_oa = ?
                  AND u.id_asignatura = oa.id_asignatura
            `).get(id_unidad, id_oa);

            if (!relacion) {
                return res.status(404).json({
                    mensaje: "La unidad y el OA no están relacionados"
                });
            }

            if (relacion.id_docente_unidad !== req.usuario.id) {
                return res.status(403).json({
                    mensaje: "Esta unidad no pertenece al docente"
                });
            }

            if (relacion.estado_unidad !== "BORRADOR") {
                return res.status(409).json({
                    mensaje: "La unidad no permite nuevos contenidos en su estado actual"
                });
            }

            // El docente se obtiene del JWT validado
            const idDocente = req.usuario.id;

            // Guardar el contenido en SQLite
            const resultado = db.prepare(`
                INSERT INTO CONTENIDO (
                    id_unidad_oa,
                    id_docente,
                    titulo,
                    explicacion,
                    origen,
                    estado
                )
                VALUES (?, ?, ?, ?, ?, ?)
            `).run(
                relacion.id_unidad_oa,
                idDocente,
                titulo.trim(),
                explicacion.trim(),
                "DOCENTE",
                "BORRADOR"
            );

            return res.status(201).json({
                mensaje: "Contenido creado correctamente",
                contenido: {
                    id: Number(resultado.lastInsertRowid),
                    titulo: titulo.trim(),
                    id_docente: idDocente,
                    estado: "BORRADOR"
                }
            });

        } catch (error) {
            console.error("Error al crear contenido:", error);

            return res.status(500).json({
                mensaje: "Error interno al guardar el contenido"
            });
        }
    }
);

// Consultar contenidos creados por el docente
router.get(
    "/mis",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const contenidos = db.prepare(`
            SELECT
                id_contenido,
                titulo,
                explicacion,
                estado,
                origen
            FROM CONTENIDO
            WHERE id_docente = ?
            ORDER BY id_contenido DESC
        `).all(req.usuario.id);

        res.json({ contenidos });
    }
);

// Consultar unidades en borrador para crear contenidos
router.get(
    "/opciones",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        try {
            const opciones = db.prepare(`
                SELECT
                    u.id_unidad,
                    u.titulo AS unidad,
                    oa.id_oa,
                    oa.codigo_oficial AS objetivo,
                    a.nombre AS asignatura
                FROM UNIDAD u
                JOIN ASIGNATURA a
                    ON a.id_asignatura = u.id_asignatura
                JOIN UNIDAD_OA uo
                    ON uo.id_unidad = u.id_unidad
                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa
                WHERE u.estado = 'BORRADOR'
                  AND oa.id_asignatura = u.id_asignatura
                  AND u.id_docente = ?
                ORDER BY a.nombre, u.id_unidad
            `).all(req.usuario.id);

            res.json({ opciones });

        } catch (error) {
            console.error(error);

            res.status(500).json({
                mensaje: "Error al consultar unidades"
            });
        }
    }
);

// Contenidos de una unidad, visibles solo para su docente responsable.
router.get(
    "/unidad/:id",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        const idUnidad = Number(req.params.id);
        if (!Number.isSafeInteger(idUnidad) || idUnidad <= 0) {
            return res.status(400).json({ mensaje: "Identificador inválido" });
        }
        try {
            const unidad = db.prepare(`
                SELECT id_unidad, id_docente FROM UNIDAD WHERE id_unidad = ?
            `).get(idUnidad);
            if (!unidad) return res.status(404).json({ mensaje: "Unidad no encontrada" });
            if (unidad.id_docente !== req.usuario.id) {
                return res.status(403).json({ mensaje: "Unidad de otro docente" });
            }

            const contenidos = db.prepare(`
                SELECT c.id_contenido, c.titulo, c.explicacion, c.estado
                FROM CONTENIDO c
                JOIN UNIDAD_OA uo ON uo.id_unidad_oa = c.id_unidad_oa
                WHERE uo.id_unidad = ? AND c.id_docente = ?
                ORDER BY c.id_contenido DESC
            `).all(idUnidad, req.usuario.id);
            return res.json({ contenidos });
        } catch (error) {
            console.error("Error al consultar contenidos de la unidad:", error);
            return res.status(500).json({ mensaje: "Error al obtener contenidos" });
        }
    }
);

// Editar un contenido propio, únicamente mientras la unidad es BORRADOR.
router.patch(
    "/:id",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        const idContenido = Number(req.params.id);
        const { titulo, explicacion } = req.body || {};
        if (
            !Number.isSafeInteger(idContenido) || idContenido <= 0 ||
            typeof titulo !== "string" || !titulo.trim() || titulo.trim().length > 150 ||
            typeof explicacion !== "string" || !explicacion.trim() ||
            explicacion.trim().length > 4000
        ) {
            return res.status(400).json({ mensaje: "Datos del contenido no válidos" });
        }
        try {
            const editar = db.transaction(() => {
                const contenido = db.prepare(`
                    SELECT c.id_contenido, c.id_docente, u.id_docente AS docente_unidad,
                           u.estado AS estado_unidad
                    FROM CONTENIDO c
                    JOIN UNIDAD_OA uo ON uo.id_unidad_oa = c.id_unidad_oa
                    JOIN UNIDAD u ON u.id_unidad = uo.id_unidad
                    WHERE c.id_contenido = ?
                `).get(idContenido);

                if (!contenido) return { codigo: 404, mensaje: "Contenido no encontrado" };
                if (contenido.id_docente !== req.usuario.id ||
                    contenido.docente_unidad !== req.usuario.id) {
                    return { codigo: 403, mensaje: "No puedes editar este contenido" };
                }
                if (contenido.estado_unidad !== "BORRADOR") {
                    return { codigo: 409, mensaje: "La unidad no admite cambios" };
                }

                db.prepare(`
                    UPDATE CONTENIDO
                    SET titulo = ?, explicacion = ?, estado = 'BORRADOR'
                    WHERE id_contenido = ?
                `).run(titulo.trim(), explicacion.trim(), idContenido);

                return {
                    codigo: 200,
                    mensaje: "Contenido actualizado correctamente",
                    contenido: {
                        id_contenido: idContenido,
                        titulo: titulo.trim(),
                        explicacion: explicacion.trim(),
                        estado: "BORRADOR"
                    }
                };
            });

            const respuesta = editar();
            return res.status(respuesta.codigo).json(respuesta);
        } catch (error) {
            console.error("Error al editar contenido:", error);
            return res.status(500).json({ mensaje: "Error al actualizar el contenido" });
        }
    }
);

module.exports = router;