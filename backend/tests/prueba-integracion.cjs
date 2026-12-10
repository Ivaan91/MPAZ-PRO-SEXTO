'use strict';
// Requiere los tres servicios activos con bases de demostración y seeds ejecutados.
// Crea una unidad de prueba nueva; no borra datos. No usar en una base productiva.
const assert = require('node:assert/strict');
const U = 'http://127.0.0.1:3001', A = 'http://127.0.0.1:3002', R = 'http://127.0.0.1:3003';
async function peticion(base, ruta, { token, method = 'GET', body, status = 200 } = {}) {
    const headers = { Accept: 'application/json' };
    if (token) headers.Authorization = `Bearer ${token}`;
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    let res;
    try { res = await fetch(base + ruta, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), signal: AbortSignal.timeout(15000) }); }
    catch (e) { throw new Error(`${method} ${base}${ruta}: no se pudo conectar (${e.message})`); }
    const texto = await res.text();
    if (res.status !== status) throw new Error(`${method} ${base}${ruta}: esperado HTTP ${status}, recibido ${res.status}. ${ruta === '/auth/login' ? '' : texto.slice(0, 400)}`);
    let json;
    try { json = JSON.parse(texto); } catch { throw new Error(`${method} ${ruta}: respuesta no es JSON`); }
    console.log(`OK ${res.status} ${method} ${ruta}`);
    return json;
}
async function login(usuario, clave, rol) {
    const datos = await peticion(U, '/auth/login', { method: 'POST', body: { usuario, clave } });
    assert.equal(datos.usuario.rol, rol);
    assert.ok(datos.token);
    return datos;
}
async function main() {
    for (const base of [U,A,R]) { const salud = await peticion(base, '/health'); assert.equal(salud.base_datos, 'Conectada'); }
    const docente = await login('javier', 'javier123', 'Docente');
    const utp = await login('andrea', 'andrea123', 'UTP');
    const estudiante = await login('sofia', 'sofia123', 'Estudiante');
    const otro = await login('camila', 'camila123', 'Docente');
    const d = docente.token, t = utp.token, e = estudiante.token;
    await peticion(U, '/auth/docentes', { status: 401 });
    await peticion(U, '/auth/docentes', { token: d, status: 403 });
    await peticion(A, '/utp/docentes', { token: e, status: 403 });
    const { docentes } = await peticion(A, '/utp/docentes', { token: t });
    assert.ok(docentes.some(x => x.id_docente === docente.usuario.id));
    assert.ok(docentes.some(x => x.id_docente === otro.usuario.id));
    const { objetivos } = await peticion(A, '/unidades/catalogos', { token: d });
    const oa = objetivos.find(x => x.codigo_oficial === 'CN06 OA 13') || objetivos[0];
    assert.ok(oa, 'Faltan los objetivos de aprendizaje; ejecutar los seeds académicos');
    const otrosCatalogos = await peticion(A, '/unidades/catalogos', { token: otro.token });
    assert.equal(otrosCatalogos.asignaturas.length, 1);
    assert.notEqual(otrosCatalogos.asignaturas[0].id_asignatura, oa.id_asignatura);
    await peticion(A, '/unidades', { token:otro.token, method:'POST', status:403, body:{id_asignatura:oa.id_asignatura,id_oa:oa.id_oa,titulo:'No permitida'} });
    const titulo = 'Prueba integracion ET '  + new Date().toISOString();
    const { unidad } = await peticion(A, '/unidades', { token: d, method:'POST', status:201, body:{ id_asignatura:oa.id_asignatura, id_oa:oa.id_oa, titulo, descripcion:'Registro ficticio de prueba' } });
    assert.match(unidad.titulo, /^Unidad \d+: /);
    const id = unidad.id_unidad;
    const { contenido } = await peticion(A, '/contenidos', { token:d, method:'POST', status:201, body:{ id_unidad:id, id_oa:oa.id_oa, titulo:'Cambios de estado', explicacion:'La fusion transforma un solido en liquido.' } });
    const actividad = await peticion(A, '/actividades', { token:d, method:'POST', status:201, body:{ id_unidad:id, titulo:'Actividad de prueba', instrucciones:'Seleccione una alternativa', max_intentos:2, preguntas:[{ id_oa:oa.id_oa, enunciado:'Que cambio convierte hielo en agua?', dificultad:'BASICA', alternativas:['Fusion','Condensacion'], correcta:0 }] } });
    const idAct = actividad.id_actividad;
    await peticion(A, `/unidades/${id}/enviar-revision`, { token:d, method:'POST' });
    const pendientes = await peticion(A, `/utp/docentes/${docente.usuario.id}/unidades?estado=EN_REVISION`, { token:t });
    assert.ok(pendientes.unidades.some(u=>u.id_unidad===id));
    await peticion(A, `/utp/unidades/${id}`, { token:t });
    await peticion(A, `/actividades/utp/unidad/${id}`, { token:t });
    await peticion(A, `/utp/unidades/${id}/decision`, { token:t, method:'POST', body:{resultado:'AUTORIZADA',observacion:''} });
    await peticion(A, `/utp/unidades/${id}/decision`, { token:t, method:'POST', status:409, body:{resultado:'AUTORIZADA'} });
    const idEst = estudiante.usuario.id;
    await peticion(A, `/asignaciones/unidades/${id}`, { token:d, method:'POST', status:201, body:{id_estudiante:idEst} });
    const disponibles = await peticion(A, '/estudiante/contenidos', { token:e });
    assert.ok(disponibles.contenidos.some(c=>c.id_contenido===contenido.id));
    await peticion(R, `/progreso/contenidos/${contenido.id}/completar`, { token:e, method:'POST', status:201 });
    await peticion(R, `/progreso/contenidos/${contenido.id}/completar`, { token:e, method:'POST' });
    const actividades = await peticion(A, '/actividades/estudiante', { token:e });
    const act = actividades.actividades.find(a=>a.id_actividad===idAct);
    assert.ok(act);
    const pregunta = act.preguntas[0];
    assert.ok(pregunta.alternativas.every(a=>!('es_correcta' in a)));
    const respuestas = { respuestas:[{id_pregunta:pregunta.id_pregunta, id_alternativa:pregunta.alternativas[0].id_alternativa}] };
    const rutaIntento = `/intentos/actividades/${idAct}`;
    const primero = await peticion(R, rutaIntento, { token:e, method:'POST', status:201, body:respuestas });
    assert.equal(primero.numero_intento,1); assert.equal(primero.porcentaje,100);
    const rutaInforme = `/informes/unidades/${id}/estudiantes/${idEst}`;
    const inf = await peticion(R, rutaInforme, { token:d });
    assert.equal(inf.informe.estado,'PENDIENTE');
    const valido = await peticion(R, rutaInforme+'/validar', { token:d, method:'POST' });
    assert.equal(valido.informe.estado,'VALIDADO');
    await peticion(R, rutaInforme, { token:e, status:403 });
    const segundo = await peticion(R, rutaIntento, { token:e, method:'POST', status:201, body:respuestas });
    assert.equal(segundo.numero_intento,2);
    await peticion(R, rutaIntento, { token:e, method:'POST', status:409, body:respuestas });
    const nuevo = await peticion(R, rutaInforme, { token:d });
    assert.equal(nuevo.informe.estado,'PENDIENTE');
    const progreso = await peticion(R, '/progreso/mis', { token:e });
    assert.equal(progreso.unidades.find(u=>u.id_unidad===id).porcentaje_avance,100);
    console.log(`\nPRUEBA COMPLETA OK. Unidad ficticia creada: ${id}.`);
}
if (process.argv.includes('--run')) main().catch(e=>{console.error('FALLO:',e.message);process.exitCode=1;});
else console.log('Este script crea datos ficticios. Ejecute node tests/prueba-integracion.cjs --run con los servicios activos.');
