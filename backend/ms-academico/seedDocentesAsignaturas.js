// Configuración inicial local: lee identidades de Usuarios solo durante este seed.
// Los servicios en ejecución conservan sus propias bases de datos y APIs.
const db = require("./database");
const asignaciones = [
    ["javier", "Ciencias Naturales"],
    ["camila", "Matemática"],
    ["valentina", "Lenguaje y Comunicación"],
    ["diego", "Historia, Geografía y Ciencias Sociales"]
];
async function main() {
    const configurar = db.transaction(async () => {
        for (const [usuario, nombre] of asignaciones) {
            const docente = await db.prepare(`SELECT u.id_usuario FROM mpaz_usuarios.USUARIO u
                JOIN mpaz_usuarios.ROL r ON r.id_rol = u.id_rol
                WHERE u.nombre_usuario = ? AND r.nombre = 'Docente' AND u.activo = 1`).get(usuario);
            const asignatura = await db.prepare('SELECT id_asignatura FROM ASIGNATURA WHERE nombre = ?').get(nombre);
            if (!docente || !asignatura) throw new Error('Falta el docente o asignatura: ' + usuario + ' / ' + nombre);
            const id = asignatura.id_asignatura, d = docente.id_usuario;
            const existente = await db.prepare('SELECT id_docente, id_asignatura FROM DOCENTE_ASIGNATURA WHERE id_asignatura = ? OR id_docente = ?').all(id, d);
            if (existente.some(x => x.id_docente !== d || x.id_asignatura !== id)) throw new Error('Asignación previa incompatible: ' + nombre);
            await db.prepare('INSERT INTO DOCENTE_ASIGNATURA (id_asignatura,id_docente) VALUES (?,?) ON DUPLICATE KEY UPDATE id_docente = id_docente').run(id, d);
            const unidades = await db.prepare('SELECT id_unidad, id_docente, titulo, estado FROM UNIDAD WHERE id_asignatura = ? ORDER BY id_unidad FOR UPDATE').all(id);
            // Solo adoptar la unidad de ejemplo del seed original. No transferir otras unidades.
            for (const u of unidades) {
                if (u.id_docente !== d && !(u.id_docente === null && nombre === 'Ciencias Naturales' && u.estado === 'BORRADOR' && u.titulo === 'Materia y sus transformaciones')) {
                    throw new Error('Unidad con propietario incompatible: ' + u.id_unidad + '. Revisar manualmente; no se modificaron datos.');
                }
            }
            let siguiente = Math.max(0, ...unidades.map(u => Number(/^Unidad (\d+): /.exec(u.titulo)?.[1] || 0)));
            const usados = new Set();
            for (const u of unidades) {
                const n = /^Unidad (\d+): /.exec(u.titulo);
                if (n && usados.has(Number(n[1]))) throw new Error('Número de unidad duplicado: ' + nombre);
                if (n) usados.add(Number(n[1]));
                const titulo = n ? u.titulo : `Unidad ${++siguiente}: ${u.titulo}`;
                await db.prepare('UPDATE UNIDAD SET id_docente = ?, titulo = ? WHERE id_unidad = ?').run(d, titulo, u.id_unidad);
            }
            console.log(usuario + ' → ' + nombre);
        }
    });
    await configurar();
    console.log('Asignaciones y numeración preparadas.');
}
main().catch(e => { console.error(e.message); process.exitCode = 1; }).finally(() => db.close());
