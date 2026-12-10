async function main() {
const db = require("./database");
try {
    const crearUnidad = db.transaction(async () => {
        const asignatura = (await db.prepare(`
            SELECT id_asignatura
            FROM ASIGNATURA
            WHERE nombre = ?
        `).get("Ciencias Naturales"));
        const oa = (await db.prepare(`
            SELECT id_oa
            FROM OBJETIVO_APRENDIZAJE
            WHERE codigo_oficial = ?
        `).get("CN06 OA 13"));
        if (!asignatura || !oa) {
            throw new Error("Primero debes ejecutar node seed.js");
        }
        const titulo = "Unidad de prueba docente";
        let unidad = (await db.prepare(`
            SELECT id_unidad
            FROM UNIDAD
            WHERE id_asignatura = ?
              AND titulo = ?
        `).get(asignatura.id_asignatura, titulo));
        if (!unidad) {
            const resultado = (await db.prepare(`
                INSERT INTO UNIDAD
                (id_asignatura, titulo, estado)
                VALUES (?, ?, 'BORRADOR')
            `).run(asignatura.id_asignatura, titulo));
            unidad = {
                id_unidad: Number(resultado.lastInsertRowid)
            };
        }
        (await db.prepare(`
            INSERT INTO UNIDAD_OA
            (id_unidad, id_oa)
            VALUES (?, ?) ON DUPLICATE KEY UPDATE id_unidad_oa = id_unidad_oa`).run(unidad.id_unidad, oa.id_oa));
        return unidad;
    });
    console.log("Unidad preparada:", (await crearUnidad()));
}
finally {
    (await db.close());
}

}
main().catch(error => { console.error(error); process.exitCode = 1; }).finally(async () => { await require("./database").close(); });
