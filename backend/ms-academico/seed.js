
const db = require("./database");

// Registrar los datos académicos de prueba
const cargarDatos = db.transaction(() => {

    // 1. Crear asignatura
    db.prepare(`
        INSERT OR IGNORE INTO ASIGNATURA (nombre)
        VALUES (?)
    `).run("Ciencias Naturales");

    const asignatura = db.prepare(`
        SELECT id_asignatura
        FROM ASIGNATURA
        WHERE nombre = ?
    `).get("Ciencias Naturales");

    // 2. Buscar o crear unidad
    let unidad = db.prepare(`
        SELECT id_unidad
        FROM UNIDAD
        WHERE id_asignatura = ? AND titulo = ?
    `).get(
        asignatura.id_asignatura,
        "Materia y sus transformaciones"
    );

    if (!unidad) {
        const resultado = db.prepare(`
            INSERT INTO UNIDAD (id_asignatura, titulo)
            VALUES (?, ?)
        `).run(
            asignatura.id_asignatura,
            "Materia y sus transformaciones"
        );

        unidad = {
            id_unidad: resultado.lastInsertRowid
        };
    }

    // 3. Crear objetivo de aprendizaje
    db.prepare(`
        INSERT OR IGNORE INTO OBJETIVO_APRENDIZAJE
        (id_asignatura, codigo_oficial, descripcion)
        VALUES (?, ?, ?)
    `).run(
        asignatura.id_asignatura,
        "CN06 OA 13",
        "Demostrar, mediante la investigación experimental, los cambios de estado de la materia, como fusión, evaporación, ebullición, condensación, solidificación y sublimación."
    );

    const oa = db.prepare(`
        SELECT id_oa, id_asignatura
        FROM OBJETIVO_APRENDIZAJE
        WHERE codigo_oficial = ?
    `).get("CN06 OA 13");

    if (oa.id_asignatura !== asignatura.id_asignatura) {
        throw new Error("El OA pertenece a otra asignatura");
    }

    // 4. Relacionar unidad con objetivo
    db.prepare(`
        INSERT OR IGNORE INTO UNIDAD_OA
        (id_unidad, id_oa)
        VALUES (?, ?)
    `).run(unidad.id_unidad, oa.id_oa);

    // Mostrar los identificadores
    return {
        id_asignatura: asignatura.id_asignatura,
        id_unidad: unidad.id_unidad,
        id_oa: oa.id_oa
    };
});

try {
    const resultado = cargarDatos();

    console.log("Datos académicos registrados");
    console.table([resultado]);

} finally {
    db.close();
}
