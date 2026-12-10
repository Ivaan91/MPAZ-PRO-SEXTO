async function main() {
const db = require("./database");
// Registrar los datos académicos de prueba
const cargarDatos = db.transaction(async () => {
    // 1. Crear asignatura
    (await db.prepare(`
        INSERT INTO ASIGNATURA (nombre)
        VALUES (?) ON DUPLICATE KEY UPDATE id_asignatura = id_asignatura`).run("Ciencias Naturales"));
    const asignatura = (await db.prepare(`
        SELECT id_asignatura
        FROM ASIGNATURA
        WHERE nombre = ?
    `).get("Ciencias Naturales"));
    // 2. Buscar o crear unidad
    let unidad = (await db.prepare(`
        SELECT id_unidad
        FROM UNIDAD
        WHERE id_asignatura = ? AND (titulo = ? OR titulo LIKE CONCAT('Unidad %: ', ?))
    `).get(asignatura.id_asignatura, "Materia y sus transformaciones", "Materia y sus transformaciones"));
    if (!unidad) {
        const resultado = (await db.prepare(`
            INSERT INTO UNIDAD (id_asignatura, titulo)
            VALUES (?, ?)
        `).run(asignatura.id_asignatura, "Materia y sus transformaciones"));
        unidad = {
            id_unidad: resultado.lastInsertRowid
        };
    }
    // 3. Crear objetivo de aprendizaje
    (await db.prepare(`
        INSERT INTO OBJETIVO_APRENDIZAJE
        (id_asignatura, codigo_oficial, descripcion)
        VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE id_oa = id_oa`).run(asignatura.id_asignatura, "CN06 OA 13", "Demostrar, mediante la investigación experimental, los cambios de estado de la materia, como fusión, evaporación, ebullición, condensación, solidificación y sublimación."));
    const oa = (await db.prepare(`
        SELECT id_oa, id_asignatura
        FROM OBJETIVO_APRENDIZAJE
        WHERE codigo_oficial = ?
    `).get("CN06 OA 13"));
    if (oa.id_asignatura !== asignatura.id_asignatura) {
        throw new Error("El OA pertenece a otra asignatura");
    }
    // 4. Relacionar unidad con objetivo
    (await db.prepare(`
        INSERT INTO UNIDAD_OA
        (id_unidad, id_oa)
        VALUES (?, ?) ON DUPLICATE KEY UPDATE id_unidad_oa = id_unidad_oa`).run(unidad.id_unidad, oa.id_oa));
    // Mostrar los identificadores
    return {
        id_asignatura: asignatura.id_asignatura,
        id_unidad: unidad.id_unidad,
        id_oa: oa.id_oa
    };
});
try {
    const resultado = (await cargarDatos());
    console.log("Datos académicos registrados");
    console.table([resultado]);
}
finally {
    (await db.close());
}

}
main().catch(error => { console.error(error); process.exitCode = 1; }).finally(async () => { await require("./database").close(); });
