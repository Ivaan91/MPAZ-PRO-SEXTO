'use strict';
const fs = require('node:fs');
const path = require('node:path');
const { AsyncLocalStorage } = require('node:async_hooks');

function crearBaseMySQL(mysql, directorio, nombreBD) {
    const pool = mysql.createPool({
        host: process.env.DB_HOST || '127.0.0.1',
        port: Number(process.env.DB_PORT || 3306),
        user: process.env.DB_USER || 'root',
        password: process.env.DB_PASSWORD || '',
        database: process.env.DB_NAME || nombreBD,
        charset: 'utf8mb4',
        allowPublicKeyRetrieval:
            (process.env.DB_HOST || '127.0.0.1') === '127.0.0.1',
        dateStrings: true,
        flags: '-FOUND_ROWS',
        connectionLimit: 5,
        waitForConnections: true,
        multipleStatements: false
    });
    const contexto = new AsyncLocalStorage();
    let cierre;
    const ready = (async () => {
        const sql = fs.readFileSync(path.join(directorio, 'schema.mysql.sql'), 'utf8');
        for (const sentencia of sql.split(';').map(s=>s.trim()).filter(Boolean)) {
            await pool.query(sentencia);
        }
        console.log('Base de datos MySQL inicializada:', process.env.DB_NAME || nombreBD);
    })();

    ready.catch(() => {});
    async function ejecutar(sql, params) {
        await ready;
        const conexion = contexto.getStore();

        if (conexion && /^\s*SELECT\s+id_progreso\s+FROM\s+PROGRESO_UNIDAD\s+WHERE/i.test(sql) && !/FOR UPDATE/i.test(sql)) {
            sql = sql.trimEnd().replace(/;$/, '') + ' FOR UPDATE';
        }
        const [datos] = await (conexion || pool).execute(sql, params);
        return datos;
    }
    const db = {
        ready,
        prepare(sql) {
            return {
                async get(...params) { return (await ejecutar(sql, params))[0]; },
                async all(...params) { return await ejecutar(sql, params); },
                async run(...params) {
                    const r = await ejecutar(sql, params);
                    return { changes: r.affectedRows, lastInsertRowid: r.insertId };
                }
            };
        },
        transaction(fn) {
            const ejecutarTransaccion = async (...args) => {
                await ready;
                if (contexto.getStore()) throw new Error('Transacciones anidadas no admitidas');
                const con = await pool.getConnection();
                try {
                    await con.query('SET TRANSACTION ISOLATION LEVEL READ COMMITTED');
                    await con.beginTransaction();
                    const resultado = await contexto.run(con, () => fn(...args));
                    await con.commit();
                    return resultado;
                } catch (error) {
                    try { await con.rollback(); } catch (_) {}
                    throw error;
                } finally { con.release(); }
            };
            ejecutarTransaccion.immediate = ejecutarTransaccion;
            return ejecutarTransaccion;
        },
        async mapSeries(lista, fn) {
            const resultado=[];
            for (let i=0;i<lista.length;i++) resultado.push(await fn(lista[i],i,lista));
            return resultado;
        },
        async forEachSeries(lista, fn) {
            for (let i=0;i<lista.length;i++) await fn(lista[i],i,lista);
        },
        async close() { if (!cierre) cierre=pool.end(); return cierre; }
    };
    return db;
}
module.exports = { crearBaseMySQL };
