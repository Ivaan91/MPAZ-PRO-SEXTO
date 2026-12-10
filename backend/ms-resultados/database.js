require("dotenv").config({ path: require("node:path").join(__dirname, ".env") });
const mysql = require("mysql2/promise");
const { crearBaseMySQL } = require("../mysqlDatabase");
module.exports = crearBaseMySQL(mysql, __dirname, "mpaz_resultados");
