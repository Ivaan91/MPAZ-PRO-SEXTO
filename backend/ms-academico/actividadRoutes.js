const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");

const router = express.Router();

const entero = (n) => Number.isSafeInteger(n) && n > 0;
const texto = (s, max) =>
    typeof s === "string" &&
    s.trim().length > 0 &&
    s.trim().length <= max;

function validarPreguntas(preguntas) {
    if (
        !Array.isArray(preguntas) ||
        preguntas.length < 1 ||
        preguntas.length > 20
    ) return false;

    return preguntas.every((p) =>
        entero(p.id_oa) &&
        texto(p.enunciado, 1000) &&
        ["BASICA", "MEDIA", "AVANZADA"].includes(p.dificultad) &&
        Array.isArray(p.alternativas) &&
        p.alternativas.length >= 2 &&
        p.alternativas.length <= 5 &&
        p.alternativas.every((a) => texto(a, 500)) &&
        new Set(
            p.alternativas.map((a) => a.trim().toLowerCase())
        ).size === p.alternativas.length &&
        Number.isSafeInteger(p.correcta) &&
        p.correcta >= 0 &&
        p.correcta < p.alternativas.length
    );
}

// La solución solo se entrega a Docente y UTP.
function consultarActividades(filtroSql, params, incluirSoluciones) {
    const actividades = db.prepare(`
        SELECT
            ac.id_actividad,
            ac.id_unidad,
            ac.titulo,
            ac.tipo,
            ac.instrucciones,
            ac.max_intentos,
            u.titulo AS unidad,
            u.estado AS estado_unidad,
            a.nombre AS asignatura
        FROM ACTIVIDAD ac
        JOIN UNIDAD u ON u.id_unidad = ac.id_unidad
        JOIN ASIGNATURA a
            ON a.id_asignatura = u.id_asignatura
        WHERE ${filtroSql}
        ORDER BY ac.id_actividad DESC
    `).all(...params);

    const buscarPreguntas = db.prepare(`
        SELECT
            p.id_pregunta,
            p.id_unidad_oa,
            p.enunciado,
            p.dificultad,
            p.orden,
            oa.id_oa,
            oa.codigo_oficial AS objetivo
        FROM PREGUNTA p
        JOIN UNIDAD_OA uo
            ON uo.id_unidad_oa = p.id_unidad_oa
        JOIN OBJETIVO_APRENDIZAJE oa
            ON oa.id_oa = uo.id_oa
        WHERE p.id_actividad = ?
        ORDER BY p.orden
    `);

    const buscarAlternativas = db.prepare(`
        SELECT id_alternativa, texto, orden, es_correcta
        FROM ALTERNATIVA
        WHERE id_pregunta = ?
        ORDER BY orden
    `);

    for (const actividad of actividades) {
        actividad.preguntas = buscarPreguntas.all(
            actividad.id_actividad
        );

        for (const pregunta of actividad.preguntas) {
            pregunta.alternativas = buscarAlternativas
                .all(pregunta.id_pregunta)
                .map((a) => {
                    if (incluirSoluciones) return a;

                    return {
                        id_alternativa: a.id_alternativa,
                        texto: a.texto,
                        orden: a.orden
                    };
                });
        }
    }

    return actividades;
}

// Unidades en borrador del docente y sus OA.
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
                    uo.id_oa,
                    oa.codigo_oficial AS objetivo,
                    a.nombre AS asignatura
                FROM UNIDAD u
                JOIN ASIGNATURA a
                    ON a.id_asignatura = u.id_asignatura
                JOIN UNIDAD_OA uo
                    ON uo.id_unidad = u.id_unidad
                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa
                WHERE u.id_docente = ?
                  AND u.estado = 'BORRADOR'
                  AND oa.id_asignatura = u.id_asignatura
                ORDER BY
                    u.id_unidad DESC,
                    oa.codigo_oficial
            `).all(req.usuario.id);

            return res.json({ opciones });
        } catch (e) {
            console.error("Opciones de actividades:", e);
            return res.status(500).json({
                mensaje: "Error al consultar unidades"
            });
        }
    }
);

// Crear actividad y preguntas en una transacción.
router.post(
    "/",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        const {
            id_unidad,
            titulo,
            instrucciones,
            max_intentos,
            preguntas
        } = req.body || {};

        if (
            !entero(id_unidad) ||
            !texto(titulo, 150) ||
            !texto(instrucciones, 2000) ||
            !Number.isSafeInteger(max_intentos) ||
            max_intentos < 1 ||
            max_intentos > 10 ||
            !validarPreguntas(preguntas)
        ) {
            return res.status(400).json({
                mensaje: "Datos de actividad o preguntas inválidos"
            });
        }

        try {
            const crear = db.transaction(() => {
                const unidad = db.prepare(`
                    SELECT id_unidad, id_docente, estado
                    FROM UNIDAD
                    WHERE id_unidad = ?
                `).get(id_unidad);

                if (!unidad) {
                    return {
                        codigo: 404,
                        mensaje: "Unidad no encontrada"
                    };
                }

                if (unidad.id_docente !== req.usuario.id) {
                    return {
                        codigo: 403,
                        mensaje: "Esta unidad no pertenece al docente"
                    };
                }

                if (unidad.estado !== "BORRADOR") {
                    return {
                        codigo: 409,
                        mensaje: "Solo se pueden editar unidades en borrador"
                    };
                }

                const buscarRelacion = db.prepare(`
                    SELECT uo.id_unidad_oa
                    FROM UNIDAD_OA uo
                    JOIN OBJETIVO_APRENDIZAJE oa
                        ON oa.id_oa = uo.id_oa
                    JOIN UNIDAD u
                        ON u.id_unidad = uo.id_unidad
                    WHERE uo.id_unidad = ?
                      AND uo.id_oa = ?
                      AND oa.id_asignatura = u.id_asignatura
                `);

                const relaciones = preguntas.map((p) =>
                    buscarRelacion.get(id_unidad, p.id_oa)
                );

                if (relaciones.some((r) => !r)) {
                    return {
                        codigo: 422,
                        mensaje: "Una pregunta tiene un OA ajeno a esta unidad"
                    };
                }

                const insertActividad = db.prepare(`
                    INSERT INTO ACTIVIDAD (
                        id_unidad,
                        id_docente,
                        titulo,
                        tipo,
                        instrucciones,
                        max_intentos
                    )
                    VALUES (
                        ?, ?, ?, 'SELECCION_MULTIPLE', ?, ?
                    )
                `);

                const insertPregunta = db.prepare(`
                    INSERT INTO PREGUNTA (
                        id_actividad,
                        id_unidad_oa,
                        enunciado,
                        dificultad,
                        orden
                    )
                    VALUES (?, ?, ?, ?, ?)
                `);

                const insertAlternativa = db.prepare(`
                    INSERT INTO ALTERNATIVA (
                        id_pregunta,
                        texto,
                        es_correcta,
                        orden
                    )
                    VALUES (?, ?, ?, ?)
                `);

                const idActividad = Number(
                    insertActividad.run(
                        id_unidad,
                        req.usuario.id,
                        titulo.trim(),
                        instrucciones.trim(),
                        max_intentos
                    ).lastInsertRowid
                );

                preguntas.forEach((p, indice) => {
                    const idPregunta = Number(
                        insertPregunta.run(
                            idActividad,
                            relaciones[indice].id_unidad_oa,
                            p.enunciado.trim(),
                            p.dificultad,
                            indice + 1
                        ).lastInsertRowid
                    );

                    p.alternativas.forEach((a, j) => {
                        insertAlternativa.run(
                            idPregunta,
                            a.trim(),
                            j === p.correcta ? 1 : 0,
                            j + 1
                        );
                    });
                });

                return {
                    codigo: 201,
                    mensaje: "Actividad creada correctamente",
                    id_actividad: idActividad
                };
            });

            const respuesta = crear();
            return res.status(respuesta.codigo).json(respuesta);

        } catch (e) {
            console.error("Crear actividad:", e);
            return res.status(500).json({
                mensaje: "Error al guardar la actividad"
            });
        }
    }
);

// Actividades del docente.
router.get(
    "/mis",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        try {
            return res.json({
                actividades: consultarActividades(
                    "ac.id_docente = ? AND u.id_docente = ?",
                    [req.usuario.id, req.usuario.id],
                    true
                )
            });
        } catch (e) {
            console.error("Mis actividades:", e);
            return res.status(500).json({
                mensaje: "Error al consultar actividades"
            });
        }
    }
);

// Actividades para revisión de UTP.
router.get(
    "/utp/unidad/:id",
    autenticar,
    autorizar("UTP"),
    (req, res) => {
        const idUnidad = Number(req.params.id);

        if (!entero(idUnidad)) {
            return res.status(400).json({
                mensaje: "Unidad inválida"
            });
        }

        try {
            const unidad = db.prepare(`
                SELECT estado
                FROM UNIDAD
                WHERE id_unidad = ?
            `).get(idUnidad);

            if (!unidad) {
                return res.status(404).json({
                    mensaje: "Unidad no encontrada"
                });
            }

            if (unidad.estado !== "EN_REVISION") {
                return res.status(409).json({
                    mensaje: "La unidad ya no está pendiente de revisión"
                });
            }

            return res.json({
                actividades: consultarActividades(
                    "ac.id_unidad = ?",
                    [idUnidad],
                    true
                )
            });

        } catch (e) {
            console.error("Actividades para UTP:", e);
            return res.status(500).json({
                mensaje: "Error al consultar actividades"
            });
        }
    }
);

// Actividades asignadas y autorizadas.
// No entrega las respuestas correctas al estudiante.
router.get(
    "/estudiante",
    autenticar,
    autorizar("Estudiante"),
    (req, res) => {
        try {
            return res.json({
                actividades: consultarActividades(
                    `
                    u.estado = 'AUTORIZADA'
                    AND EXISTS (
                        SELECT 1
                        FROM ASIGNACION_UNIDAD au
                        WHERE au.id_unidad = ac.id_unidad
                          AND au.id_estudiante = ?
                    )
                    `,
                    [req.usuario.id],
                    false
                )
            });
        } catch (e) {
            console.error("Actividades asignadas:", e);
            return res.status(500).json({
                mensaje: "Error al consultar actividades"
            });
        }
    }
);

// Eliminar actividad propia mientras la unidad es borrador.
router.delete(
    "/:id",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        const id = Number(req.params.id);

        if (!entero(id)) {
            return res.status(400).json({
                mensaje: "Actividad inválida"
            });
        }

        try {
            const eliminar = db.transaction(() => {
                const actividad = db.prepare(`
                    SELECT
                        ac.id_docente,
                        u.id_docente AS docente_unidad,
                        u.estado
                    FROM ACTIVIDAD ac
                    JOIN UNIDAD u
                        ON u.id_unidad = ac.id_unidad
                    WHERE ac.id_actividad = ?
                `).get(id);

                if (!actividad) {
                    return {
                        codigo: 404,
                        mensaje: "Actividad no encontrada"
                    };
                }

                if (
                    actividad.id_docente !== req.usuario.id ||
                    actividad.docente_unidad !== req.usuario.id
                ) {
                    return {
                        codigo: 403,
                        mensaje: "No puedes eliminar esta actividad"
                    };
                }

                if (actividad.estado !== "BORRADOR") {
                    return {
                        codigo: 409,
                        mensaje: "La unidad ya no permite cambios"
                    };
                }

                db.prepare(`
                    DELETE FROM ALTERNATIVA
                    WHERE id_pregunta IN (
                        SELECT id_pregunta
                        FROM PREGUNTA
                        WHERE id_actividad = ?
                    )
                `).run(id);

                db.prepare(`
                    DELETE FROM PREGUNTA
                    WHERE id_actividad = ?
                `).run(id);

                db.prepare(`
                    DELETE FROM ACTIVIDAD
                    WHERE id_actividad = ?
                `).run(id);

                return {
                    codigo: 200,
                    mensaje: "Actividad eliminada correctamente"
                };
            });

            const respuesta = eliminar();
            return res.status(respuesta.codigo).json(respuesta);

        } catch (e) {
            console.error("Eliminar actividad:", e);
            return res.status(500).json({
                mensaje: "Error al eliminar actividad"
            });
        }
    }
);

module.exports = router;