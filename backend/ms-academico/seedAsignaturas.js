const db = require("./database");

// Asignaturas de sexto básico que incorporaremos.
// Ciencias Naturales ya se encuentra registrada.
const asignaturas = [
    "Matemática",
    "Lenguaje y Comunicación",
    "Historia, Geografía y Ciencias Sociales"
];

try {
    const registrarAsignaturas = db.transaction(() => {

        const insertar = db.prepare(`
            INSERT OR IGNORE INTO ASIGNATURA (nombre)
            VALUES (?)
        `);

        for (const nombre of asignaturas) {
            insertar.run(nombre);
        }
    });

    registrarAsignaturas();

    const resultado = db.prepare(`
        SELECT id_asignatura, nombre
        FROM ASIGNATURA
        ORDER BY nombre
    `).all();

    console.log("Asignaturas registradas correctamente:");
    console.table(resultado);

} catch (error) {
    console.error(
        "Error al registrar asignaturas:",
        error.message
    );
    process.exitCode = 1;

} finally {
    db.close();
}