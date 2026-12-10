async function main() {
const db = require("./database");
// Asignaturas de sexto básico que incorporaremos.
// Ciencias Naturales ya se encuentra registrada.
const asignaturas = [
    "Matemática",
    "Lenguaje y Comunicación",
    "Historia, Geografía y Ciencias Sociales"
];
try {
    const registrarAsignaturas = db.transaction(async () => {
        const insertar = db.prepare(`
            INSERT INTO ASIGNATURA (nombre)
            VALUES (?) ON DUPLICATE KEY UPDATE id_asignatura = id_asignatura`);
        for (const nombre of asignaturas) {
            (await insertar.run(nombre));
        }
    });
    (await registrarAsignaturas());
    const resultado = (await db.prepare(`
        SELECT id_asignatura, nombre
        FROM ASIGNATURA
        ORDER BY nombre
    `).all());
    console.log("Asignaturas registradas correctamente:");
    console.table(resultado);
}
catch (error) {
    console.error("Error al registrar asignaturas:", error.message);
    process.exitCode = 1;
}
finally {
    (await db.close());
}

}
main().catch(error => { console.error(error); process.exitCode = 1; }).finally(async () => { await require("./database").close(); });
