require("dotenv").config();
const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");
const contenidoRoutes = require("./contenidoRoutes");
const unidadRoutes = require("./unidadRoutes");
const utpRoutes = require("./utpRoutes");
const estudianteRoutes = require("./estudianteRoutes");
const asignacionRoutes = require("./asignacionRoutes");
const actividadRoutes = require("./actividadRoutes");
const correccionRoutes = require("./correccionRoutes");
const app = express();
const PORT = process.env.PORT || 3002;
// Permitir recibir datos JSON
app.use(express.json());
// Rutas de gestion academica
app.use("/contenidos", contenidoRoutes);
app.use("/unidades", unidadRoutes);
app.use("/utp", utpRoutes);
app.use("/estudiante", estudianteRoutes);
app.use("/asignaciones", asignacionRoutes);
app.use("/actividades", actividadRoutes);
// Comunicacion interna con Resultados
app.use("/interno", correccionRoutes);
// Comprobar el funcionamiento del microservicio
app.get("/health", async (req, res) => {
    try {
        await db.prepare("SELECT 1").get();
        return res.json({ mensaje: "Microservicio Academico funcionando", estado: "OK", base_datos: "Conectada" });
    } catch (error) {
        return res.status(503).json({ mensaje: "Base de datos no disponible", estado: "ERROR" });
    }
});
// Prueba de acceso exclusivo para Docente
app.get("/prueba/docente", autenticar, autorizar("Docente"), (req, res) => {
    res.json({
        mensaje: "Docente autorizado",
        usuario: req.usuario.nombre
    });
});
// Prueba de acceso exclusivo para UTP
app.get("/prueba/utp", autenticar, autorizar("UTP"), (req, res) => {
    res.json({
        mensaje: "UTP autorizado",
        usuario: req.usuario.nombre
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
    console.log(`Microservicio Academico ejecutandose en el puerto ${PORT}`);
})).catch(error => { console.error("Error al iniciar MySQL:", error.message); process.exitCode = 1; return db.close(); });
