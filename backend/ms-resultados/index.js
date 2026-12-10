require("dotenv").config();
const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");
const progresoRoutes = require("./progresoRoutes");
const intentoRoutes = require("./intentoRoutes");
const informeRoutes = require("./informeRoutes");
const app = express();
const PORT = process.env.PORT || 3003;
// Permitir recibir solicitudes JSON
app.use(express.json());
// Rutas del microservicio
app.use("/progreso", progresoRoutes);
app.use("/intentos", intentoRoutes);
app.use("/informes", informeRoutes);
// Comprobar el estado del microservicio
app.get("/health", async (req, res) => {
    try {
        (await db.prepare("SELECT 1").get());
        return res.json({
            mensaje: "Microservicio de Resultados funcionando",
            estado: "OK",
            base_datos: "Conectada"
        });
    }
    catch (error) {
        return res.status(503).json({
            mensaje: "Base de datos no disponible",
            estado: "ERROR"
        });
    }
});
// Acceso exclusivo del estudiante
app.get("/prueba/estudiante", autenticar, autorizar("Estudiante"), (req, res) => {
    return res.json({
        mensaje: "Estudiante autorizado",
        usuario: req.usuario.nombre
    });
});
// Acceso exclusivo del docente
app.get("/prueba/docente", autenticar, autorizar("Docente"), (req, res) => {
    return res.json({
        mensaje: "Docente autorizado",
        usuario: req.usuario.nombre
    });
});
// Endpoint inexistente
app.use((req, res) => {
    return res.status(404).json({
        mensaje: "Ruta no encontrada"
    });
});
// Manejo general de errores
app.use((error, req, res, next) => {
    if (error.type === "entity.parse.failed") {
        return res.status(400).json({
            mensaje: "Formato JSON invalido"
        });
    }
    console.error("Error en Resultados:", error);
    return res.status(500).json({
        mensaje: "Error interno del servidor"
    });
});
// Iniciar el microservicio
if (require.main === module) {
    db.ready.then(() => app.listen(PORT, () => {
        console.log(`Microservicio de Resultados ejecutandose en el puerto ${PORT}`);
    })).catch(error => { console.error("Error al iniciar MySQL:", error.message); process.exitCode = 1; return db.close(); });
}
module.exports = app;
