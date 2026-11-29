
require("dotenv").config();

const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const app = express();
const PORT = process.env.PORT || 3003;

// Permitir recibir solicitudes con formato JSON
app.use(express.json());

// Comprobar el estado del microservicio
app.get("/health", (req, res) => {

    try {

        db.prepare("SELECT 1").get();

        return res.json({
            mensaje: "Microservicio de Resultados funcionando",
            estado: "OK",
            base_datos: "Conectada"
        });

    } catch (error) {

        return res.status(503).json({
            mensaje: "Base de datos no disponible",
            estado: "ERROR"
        });
    }
});

// Comprobar acceso exclusivo del estudiante
app.get(
    "/prueba/estudiante",
    autenticar,
    autorizar("Estudiante"),
    (req, res) => {

        return res.json({
            mensaje: "Estudiante autorizado",
            usuario: req.usuario.nombre
        });
    }
);

// Comprobar acceso exclusivo del docente
app.get(
    "/prueba/docente",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        return res.json({
            mensaje: "Docente autorizado",
            usuario: req.usuario.nombre
        });
    }
);

// Las rutas de progreso, intentos e informes
// se incorporaran durante el desarrollo.

// Responder cuando un endpoint no existe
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

    app.listen(PORT, () => {

        console.log(
            `Microservicio de Resultados ejecutandose en el puerto ${PORT}`
        );
    });
}

module.exports = app;
