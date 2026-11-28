const db = require("./database");

try {
    const crearUnidad = db.transaction(() => {
        const asignatura = db.prepare(`
            SELECT id_asignatura
            FROM ASIGNATURA
            WHERE nombre = ?
        `).get("Ciencias Naturales");

        const oa = db.prepare(`
            SELECT id_oa
            FROM OBJETIVO_APRENDIZAJE
            WHERE codigo_oficial = ?
        `).get("CN06 OA 13");

        if (!asignatura || !oa) {
            throw new Error(
                "Primero debes ejecutar node seed.js"
            );
        }

        const titulo = "Unidad de prueba docente";

        let unidad = db.prepare(`
            SELECT id_unidad
            FROM UNIDAD
            WHERE id_asignatura = ?
              AND titulo = ?
        `).get(asignatura.id_asignatura, titulo);

        if (!unidad) {
            const resultado = db.prepare(`
                INSERT INTO UNIDAD
                (id_asignatura, titulo, estado)
                VALUES (?, ?, 'BORRADOR')
            `).run(asignatura.id_asignatura, titulo);

            unidad = {
                id_unidad: Number(resultado.lastInsertRowid)
            };
        }

        db.prepare(`
            INSERT OR IGNORE INTO UNIDAD_OA
            (id_unidad, id_oa)
            VALUES (?, ?)
        `).run(unidad.id_unidad, oa.id_oa);

        return unidad;
    });

    console.log("Unidad preparada:", crearUnidad());

} finally {
    db.close();
}