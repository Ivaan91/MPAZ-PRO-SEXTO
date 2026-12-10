require("dotenv").config();
const express = require("express");
const db = require("./database");
const authRoutes = require("./authRoutes");
const { autenticar, autorizar } = require("./authMiddleware");
// Primero creamos la aplicación Express
const app = express();
const PORT = process.env.PORT || 3001;
// Permitir recibir información JSON
app.use(express.json());
// Rutas de inicio de sesión
app.use("/auth", authRoutes);
// Ruta para comprobar el servidor
app.get("/health", async (req, res) => {
    try {
        await db.prepare("SELECT 1").get();
        return res.json({ mensaje: "Microservicio Usuarios funcionando", estado: "OK", base_datos: "Conectada" });
    } catch (error) {
        return res.status(503).json({ mensaje: "Base de datos no disponible", estado: "ERROR" });
    }
});
// Consultar al usuario autenticado
app.get("/auth/me", autenticar, (req, res) => {
    res.json({
        usuario: req.usuario
    });
});
app.get("/auth/estudiantes", autenticar, autorizar("Docente", "UTP"), async (req, res) => {
    try {
        const estudiantes = (await db.prepare(`
                SELECT
                    u.id_usuario AS id_estudiante,
                    u.nombre,
                    u.curso_ficticio
                FROM USUARIO u
                JOIN ROL r
                    ON r.id_rol = u.id_rol
                WHERE r.nombre = 'Estudiante'
                  AND u.activo = 1
                ORDER BY u.nombre
            `).all());
        return res.json({ estudiantes });
    }
    catch (error) {
        console.error("Error al consultar estudiantes:", error);
        return res.status(500).json({
            mensaje: "Error al obtener estudiantes"
        });
    }
});
// Lista de docentes activos: acceso exclusivo de UTP.
app.get("/auth/docentes", autenticar, autorizar("UTP"), async (req, res) => {
    try {
        const docentes = await db.prepare(`
            SELECT u.id_usuario AS id_docente, u.nombre
            FROM USUARIO u JOIN ROL r ON r.id_rol = u.id_rol
            WHERE r.nombre = 'Docente' AND u.activo = 1
            ORDER BY u.nombre, u.id_usuario
        `).all();
        return res.json({ docentes });
    } catch (error) {
        console.error("Error al consultar docentes:", error.message);
        return res.status(500).json({ mensaje: "No se pudieron consultar los docentes" });
    }
});
// Ruta exclusiva del Estudiante
app.get("/prueba/estudiante", autenticar, autorizar("Estudiante"), (req, res) => {
    res.json({
        mensaje: "Acceso permitido al Estudiante"
    });
});
// Ruta exclusiva del Docente
app.get("/prueba/docente", autenticar, autorizar("Docente"), (req, res) => {
    res.json({
        mensaje: "Acceso permitido al Docente"
    });
});
// Ruta exclusiva de UTP
app.get("/prueba/utp", autenticar, autorizar("UTP"), (req, res) => {
    res.json({
        mensaje: "Acceso permitido a UTP"
    });
});
// Respuestas JSON ante errores de rutas asíncronas.
app.use((req, res) => res.status(404).json({ mensaje: "Ruta no encontrada" }));
app.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    if (error.type === "entity.parse.failed") return res.status(400).json({ mensaje: "Formato JSON inválido" });
    console.error("Error del microservicio:", error.message);
    return res.status(500).json({ mensaje: "Error interno del servidor" });
});
// Iniciar el servidor
db.ready.then(() => app.listen(PORT, () => {
    console.log(`Microservicio de Usuarios ejecutándose en el puerto ${PORT}`);
})).catch(error => { console.error("Error al iniciar MySQL:", error.message); process.exitCode = 1; return db.close(); });
