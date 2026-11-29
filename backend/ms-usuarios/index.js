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
app.get("/health", (req, res) => {
    res.json({
        mensaje: "Microservicio de Usuarios funcionando",
        estado: "OK"
    });
});

// Consultar al usuario autenticado
app.get("/auth/me", autenticar, (req, res) => {
    res.json({
        usuario: req.usuario
    });
});

app.get(
    "/auth/estudiantes",
    autenticar,
    autorizar("Docente", "UTP"),
    (req, res) => {
        try {
            const estudiantes = db.prepare(`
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
            `).all();

            return res.json({ estudiantes });

        } catch (error) {
            console.error(
                "Error al consultar estudiantes:",
                error
            );

            return res.status(500).json({
                mensaje: "Error al obtener estudiantes"
            });
        }
    }
);

// Ruta exclusiva del Estudiante
app.get(
    "/prueba/estudiante",
    autenticar,
    autorizar("Estudiante"),
    (req, res) => {
        res.json({
            mensaje: "Acceso permitido al Estudiante"
        });
    }
);

// Ruta exclusiva del Docente
app.get(
    "/prueba/docente",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        res.json({
            mensaje: "Acceso permitido al Docente"
        });
    }
);

// Ruta exclusiva de UTP
app.get(
    "/prueba/utp",
    autenticar,
    autorizar("UTP"),
    (req, res) => {
        res.json({
            mensaje: "Acceso permitido a UTP"
        });
    }
);

// Iniciar el servidor
app.listen(PORT, () => {
    console.log(
        `Microservicio de Usuarios ejecutándose en el puerto ${PORT}`
    );
});
