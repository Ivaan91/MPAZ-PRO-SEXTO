
require("dotenv").config();

const express = require("express");
require("./database");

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
app.get("/health", (req, res) => {
    res.json({
        mensaje: "Microservicio Academico funcionando",
        estado: "OK"
    });
});

// Prueba de acceso exclusivo para Docente
app.get(
    "/prueba/docente",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        res.json({
            mensaje: "Docente autorizado",
            usuario: req.usuario.nombre
        });
    }
);

// Prueba de acceso exclusivo para UTP
app.get(
    "/prueba/utp",
    autenticar,
    autorizar("UTP"),
    (req, res) => {
        res.json({
            mensaje: "UTP autorizado",
            usuario: req.usuario.nombre
        });
    }
);

// Iniciar el servidor
app.listen(PORT, () => {
    console.log(
        `Microservicio Academico ejecutandose en el puerto ${PORT}`
    );
});
