CREATE TABLE IF NOT EXISTS ROL (
        id_rol INT AUTO_INCREMENT PRIMARY KEY,
        nombre VARCHAR(191) NOT NULL UNIQUE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS USUARIO (
        id_usuario INT AUTO_INCREMENT PRIMARY KEY,
        id_rol INT NOT NULL,
        nombre TEXT NOT NULL,
        nombre_usuario VARCHAR(191) NOT NULL UNIQUE,
        contrasena_hash TEXT NOT NULL,
        curso_ficticio TEXT,
        activo INT NOT NULL DEFAULT 1
            CHECK (activo IN (0, 1)),

        FOREIGN KEY (id_rol)
            REFERENCES ROL(id_rol)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
