# MPAZ PRO 6 — Backend MySQL (examen transversal)

## Aplicación del paquete
Contiene únicamente los archivos modificados y nuevos, bajo `backend/`. Extraer en la raíz del repositorio, en la rama de migración, con los servicios detenidos. No reemplaza Android, los `.env`, los `package-lock.json`, ni datos locales. Conservar los archivos nuevos de la migración inicial (incluidos `mysqlDatabase.js`, los `schema.mysql.sql` y `.env.example`).

## Preparación de MySQL
Usar MySQL 8.0.19 o superior (el upsert de informes usa un alias de fila). Crear las bases `mpaz_usuarios`, `mpaz_academico`, `mpaz_resultados` desde Workbench. El backend inicializa las tablas, no crea automáticamente las bases. Las credenciales son específicas de cada equipo. Si root da error 1045, verificar contraseña, usuario, host y puerto en Workbench. Se recomienda crear un usuario local de la aplicación, por ejemplo `mpaz_app`, con contraseña propia y permisos únicamente sobre las tres bases; no reutilizar contraseñas de otros proyectos.

Ejemplo SQL para ejecutar como administrador local (reemplazar la contraseña de ejemplo antes de ejecutar; no publicar):

```sql
CREATE DATABASE IF NOT EXISTS mpaz_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS mpaz_academico CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS mpaz_resultados CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mpaz_app'@'localhost' IDENTIFIED BY 'REEMPLAZAR_POR_CLAVE_LOCAL';
GRANT ALL PRIVILEGES ON mpaz_usuarios.* TO 'mpaz_app'@'localhost';
GRANT ALL PRIVILEGES ON mpaz_academico.* TO 'mpaz_app'@'localhost';
GRANT ALL PRIVILEGES ON mpaz_resultados.* TO 'mpaz_app'@'localhost';
```

Si la cuenta ya existe, `CREATE USER IF NOT EXISTS` no cambia su contraseña. Usar su clave real o restablecerla como administrador. No modificar la cuenta root. Configurar `.env` de cada servicio según `.env.example` (DB_NAME propio, DB_HOST=127.0.0.1, DB_PORT=3306, DB_USER y DB_PASSWORD propios). Mantener JWT_SECRET no vacío en Usuarios y una misma INTERNAL_API_KEY en Académico y Resultados. No publicar los `.env`. `allowPublicKeyRetrieval` del código existente está limitado al desarrollo local con 127.0.0.1; para despliegue remoto configurar TLS confiable.

## Arranque (PowerShell, desde la raíz)

Instalar dependencias si faltan: `npm.cmd ci` dentro de cada uno de los tres servicios. Ejecutar una vez los seeds con los servidores detenidos, en el orden:

- `backend/ms-usuarios`: `node seed.js`
- `backend/ms-academico`: `node seed.js`, `node seedAsignaturas.js`, `node seedOASextoBasico.js`

Detenerse si algún comando falla. No ejecutar `seedDocente.js` para la demostración: crea una unidad sin propietario. Abrir tres terminales, una por servicio, y ejecutar `node index.js` en cada carpeta. Los tres `/health` deben responder `estado: OK, base_datos: Conectada`.

Cuentas ficticias para demostración: `javier/javier123` (Docente), `camila/camila123` (Docente adicional), `andrea/andrea123` (UTP), `sofia/sofia123` (Estudiante). El seed no reemplaza credenciales de usuarios existentes.

## Nuevas rutas para Iván (Android / Retrofit)

Todas requieren `Authorization: Bearer <JWT>` de UTP. El frontend no debe acceder directamente a MySQL.

- Usuarios 3001: `GET /auth/docentes`: `{docentes:[{id_docente:2,nombre:"..."}]}`. Solo docentes activos, sin credenciales.
- Académico 3002: `GET /utp/docentes`: `{docentes:[{id_docente:2,nombre:"...",total_unidades:2,pendientes:1,autorizadas:1,borradores:0,rechazadas:0}]}`. Incluye docentes sin unidades con contadores en cero.
- Académico 3002: `GET /utp/docentes/{id}/unidades`: `{docente:{id_docente:2,nombre:"..."},unidades:[{id_unidad:1,id_docente:2,titulo:"...",descripcion:null,estado:"EN_REVISION",version:1,asignatura:"...",total_contenidos:1,total_actividades:1}]}`. `?estado=EN_REVISION` (opcional); otros valores: BORRADOR, AUTORIZADA, RECHAZADA. Los identificadores son ejemplos, no valores fijos.
- Reutilizar `GET /utp/unidades/{id}`, `GET /actividades/utp/unidad/{id}` (actividades en revisión), `POST /utp/unidades/{id}/decision` para la revisión. Autorizar/rechazar únicamente unidades pendientes. No se modificó Android en este paquete.

## Prueba de integración
Con los tres servidores activos y los seeds ejecutados, desde la raíz del proyecto:

```
node backend/tests/prueba-integracion.cjs --run
```

Crea una unidad ficticia adicional en la base de demostración, registra contenido y actividad, autoriza como UTP, asigna a estudiante, comprueba el progreso, los intentos, el informe y sus permisos. No ejecutarlo contra una base productiva ni usar su unidad como parte del límite de unidades de la presentación final. Utilizar una base de pruebas separada si se requiere mantener intacta la demo. El script no borra datos ni imprime los tokens. Si falla, indica el endpoint y estado HTTP esperado/recibido. Esta prueba requiere MySQL activo, y todavía no se ha ejecutado contra MySQL real en el entorno de preparación del paquete.

No se migran los registros antiguos de SQLite. Conserva sus archivos si necesitas volver a la versión anterior.
