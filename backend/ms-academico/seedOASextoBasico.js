const db = require("./database");

// Objetivos de Aprendizaje de 6.º básico.
// Descripciones resumidas a partir del Currículum Nacional.

const asignaturas = [
    {
        nombre: "Matemática",
        objetivos: [
            {
                codigo: "MA06 OA 06",
                descripcion:
                    "Resolver adiciones y sustracciones de fracciones propias, impropias y números mixtos, con numeradores y denominadores de hasta dos dígitos."
            },
            {
                codigo: "MA06 OA 08",
                descripcion:
                    "Resolver problemas rutinarios y no rutinarios que involucren sumas y restas de fracciones, números mixtos o decimales hasta la milésima."
            }
        ]
    },
    {
        nombre: "Lenguaje y Comunicación",
        objetivos: [
            {
                codigo: "LE06 OA 03",
                descripcion:
                    "Leer diversas obras literarias, como cuentos, poemas, leyendas y novelas, para ampliar el conocimiento del mundo y desarrollar la imaginación."
            },
            {
                codigo: "LE06 OA 04",
                descripcion:
                    "Analizar narraciones leídas, considerando las acciones principales, los personajes, sus motivaciones, el ambiente y las características del relato."
            }
        ]
    },
    {
        nombre: "Historia, Geografía y Ciencias Sociales",
        objetivos: [
            {
                codigo: "HI06 OA 02",
                descripcion:
                    "Explicar el proceso de independencia de Chile, considerando sus protagonistas, acontecimientos, conflictos y etapas principales."
            },
            {
                codigo: "HI06 OA 09",
                descripcion:
                    "Explicar y dar ejemplos de aspectos que han cambiado y aspectos que se han mantenido en la sociedad chilena a lo largo de su historia."
            }
        ]
    }
];

try {

    const registrarObjetivos = db.transaction(() => {

        const buscarAsignatura = db.prepare(`
            SELECT id_asignatura
            FROM ASIGNATURA
            WHERE nombre = ?
        `);

        const buscarObjetivo = db.prepare(`
            SELECT id_oa, id_asignatura
            FROM OBJETIVO_APRENDIZAJE
            WHERE codigo_oficial = ?
        `);

        const insertarObjetivo = db.prepare(`
            INSERT INTO OBJETIVO_APRENDIZAJE (
                id_asignatura,
                codigo_oficial,
                descripcion
            )
            VALUES (?, ?, ?)
        `);

        for (const asignatura of asignaturas) {

            const registro = buscarAsignatura.get(
                asignatura.nombre
            );

            if (!registro) {
                throw new Error(
                    "Asignatura no encontrada: " +
                    asignatura.nombre
                );
            }

            for (const objetivo of asignatura.objetivos) {

                const existente = buscarObjetivo.get(
                    objetivo.codigo
                );

                if (existente) {

                    if (
                        existente.id_asignatura !==
                        registro.id_asignatura
                    ) {
                        throw new Error(
                            "El OA pertenece a otra asignatura: " +
                            objetivo.codigo
                        );
                    }

                    console.log(
                        "Ya existe: " + objetivo.codigo
                    );

                    continue;
                }

                insertarObjetivo.run(
                    registro.id_asignatura,
                    objetivo.codigo,
                    objetivo.descripcion
                );

                console.log(
                    "Registrado: " + objetivo.codigo
                );
            }
        }

    });

    registrarObjetivos();

    // Mostrar todos los objetivos registrados.
    const resultado = db.prepare(`
        SELECT
            a.nombre AS asignatura,
            oa.codigo_oficial AS objetivo,
            oa.descripcion
        FROM OBJETIVO_APRENDIZAJE oa
        JOIN ASIGNATURA a
            ON a.id_asignatura = oa.id_asignatura
        ORDER BY a.nombre, oa.codigo_oficial
    `).all();

    console.log("\nCATALOGO DE OBJETIVOS:");
    console.table(resultado);

    console.log(
        "Total de OA registrados: " + resultado.length
    );

} catch (error) {

    console.error(
        "Error al registrar objetivos:",
        error.message
    );

    process.exitCode = 1;

} finally {

    db.close();

}