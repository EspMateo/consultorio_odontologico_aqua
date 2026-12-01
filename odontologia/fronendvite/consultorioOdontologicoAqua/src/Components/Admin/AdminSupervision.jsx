import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import { formatearFecha, mensajeDeError, textoValor } from './adminUtils';

/**
 * Supervisión: vista global de SOLO LECTURA de los datos de todos los usuarios.
 * Sin botones de crear/editar/borrar ni campos editables. Abrir el detalle de un
 * paciente o de una historia clínica queda registrado en la auditoría.
 */

const PESTANAS = [
  { id: 'pacientes', etiqueta: 'Pacientes' },
  { id: 'citas', etiqueta: 'Citas' },
  { id: 'historias', etiqueta: 'Historias clínicas' },
  { id: 'actividad', etiqueta: 'Actividad por usuario' },
  { id: 'auditoria', etiqueta: 'Auditoría' },
];

const TAMANIO = 20;

const get = (ruta, params) => axios.get(buildApiUrl(`admin/supervision/${ruta}`), { params });

// Quita los filtros vacíos para no mandarlos al backend
const limpiar = (filtros) => Object.fromEntries(Object.entries(filtros).filter(([, v]) => v !== '' && v != null));

function Resumen() {
  const [datos, setDatos] = useState(null);
  useEffect(() => {
    get('resumen').then((r) => setDatos(r.data)).catch(() => setDatos(false));
  }, []);
  if (datos === false) return <div className="admin-alerta error">No se pudo cargar el resumen.</div>;
  if (!datos) return <div className="admin-resumen">Cargando resumen...</div>;
  const items = [
    ['Usuarios pendientes', datos.usuarios.pendientes],
    ['Usuarios activos', datos.usuarios.activos],
    ['Usuarios inactivos', datos.usuarios.inactivos],
    ['Pacientes', datos.pacientes],
    ['Citas próximas', datos.citas.proximas],
    ['Citas pasadas', datos.citas.pasadas],
    ['Citas canceladas', datos.citas.canceladas ?? 'No se registran'],
    ['Historias clínicas', datos.historiasClinicas],
  ];
  return (
    <dl className="admin-resumen">
      {items.map(([etiqueta, valor]) => (
        <div key={etiqueta}><dt>{etiqueta}</dt><dd>{valor}</dd></div>
      ))}
    </dl>
  );
}

function Paginador({ pagina, onCambiar }) {
  if (!pagina || pagina.totalPaginas <= 1) {
    return pagina ? <div className="admin-paginador">{pagina.totalElementos} resultado(s)</div> : null;
  }
  return (
    <div className="admin-paginador">
      <button type="button" className="admin-btn" disabled={pagina.pagina === 0}
        onClick={() => onCambiar(pagina.pagina - 1)}>Anterior</button>
      <span>Página {pagina.pagina + 1} de {pagina.totalPaginas} · {pagina.totalElementos} resultado(s)</span>
      <button type="button" className="admin-btn" disabled={pagina.pagina + 1 >= pagina.totalPaginas}
        onClick={() => onCambiar(pagina.pagina + 1)}>Siguiente</button>
    </div>
  );
}

/** Tabla de solo lectura: cada fila se puede abrir para ver su detalle. */
function Tabla({ columnas, filas, onAbrir, cargando }) {
  return (
    <div className="admin-tabla-wrap">
      <table className="admin-tabla">
        <thead><tr>{columnas.map((c) => <th key={c.titulo}>{c.titulo}</th>)}</tr></thead>
        <tbody>
          {cargando ? (
            <tr><td colSpan={columnas.length} className="admin-vacio">Cargando...</td></tr>
          ) : filas.length === 0 ? (
            <tr><td colSpan={columnas.length} className="admin-vacio">Sin resultados.</td></tr>
          ) : filas.map((fila, i) => (
            <tr key={fila.id ?? fila.usuarioId ?? i} className={onAbrir ? 'clickeable' : ''}
              onClick={onAbrir ? () => onAbrir(fila) : undefined}
              tabIndex={onAbrir ? 0 : undefined}
              onKeyDown={onAbrir ? (e) => { if (e.key === 'Enter') onAbrir(fila); } : undefined}>
              {columnas.map((c) => <td key={c.titulo}>{c.valor(fila)}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Lista de datos de solo lectura (sin inputs). */
function Datos({ datos, omitir = [] }) {
  return (
    <dl className="admin-datos">
      {Object.entries(datos)
        .filter(([clave, valor]) => !omitir.includes(clave) && !Array.isArray(valor))
        .map(([clave, valor]) => (
          <div key={clave}><dt>{clave}</dt><dd>{textoValor(valor)}</dd></div>
        ))}
    </dl>
  );
}

const colCitas = [
  { titulo: 'Fecha', valor: (c) => formatearFecha(c.fecha) },
  { titulo: 'Hora', valor: (c) => c.hora?.slice(0, 5) },
  { titulo: 'Paciente', valor: (c) => c.pacienteNombre },
  { titulo: 'Profesional', valor: (c) => c.usuarioNombre },
  { titulo: 'Motivo', valor: (c) => c.motivo },
  { titulo: 'Estado', valor: (c) => (c.estado === 'PASADA' ? 'Pasada' : 'Próxima') },
];

const colHistorias = [
  { titulo: 'Creada', valor: (h) => formatearFecha(h.fechaCreacion, true) },
  { titulo: 'Paciente', valor: (h) => h.pacienteNombre },
  { titulo: 'Cita', valor: (h) => formatearFecha(h.citaFecha) },
  { titulo: 'Profesional', valor: (h) => h.usuarioNombre },
  { titulo: 'Motivo de consulta', valor: (h) => h.motivoConsulta },
];

/** Hook de listado paginado con filtros */
function useListado(ruta, filtros) {
  const [pagina, setPagina] = useState(0);
  const [resultado, setResultado] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const clave = JSON.stringify(filtros);

  useEffect(() => { setPagina(0); }, [clave]);

  useEffect(() => {
    let vigente = true;
    setCargando(true);
    const t = setTimeout(() => {
      get(ruta, { ...limpiar(JSON.parse(clave)), pagina, tamanio: TAMANIO })
        .then((r) => { if (vigente) { setResultado(r.data); setError(''); } })
        .catch((err) => { if (vigente) setError(mensajeDeError(err, 'No se pudieron cargar los datos.')); })
        .finally(() => { if (vigente) setCargando(false); });
    }, 250);
    return () => { vigente = false; clearTimeout(t); };
  }, [ruta, clave, pagina]);

  return { resultado, cargando, error, setPagina };
}

function SelectorUsuario({ usuarios, valor, onCambiar, etiqueta = 'Profesional', soloAdmins = false }) {
  return (
    <label>{etiqueta}
      <select value={valor} onChange={(e) => onCambiar(e.target.value)}>
        <option value="">Todos</option>
        {usuarios.filter((u) => !soloAdmins || u.rol === 'ADMIN').map((u) => (
          <option key={u.usuarioId} value={u.usuarioId}>{u.name} ({u.email})</option>
        ))}
      </select>
    </label>
  );
}

function DetalleHistoria({ id, onVolver }) {
  const [historia, setHistoria] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => {
    get(`historias/${id}`).then((r) => setHistoria(r.data))
      .catch((err) => setError(mensajeDeError(err, 'No se pudo cargar la historia clínica.')));
  }, [id]);
  return (
    <div className="admin-panel">
      <button type="button" className="admin-btn" onClick={onVolver}>← Volver</button>
      <h2>Historia clínica #{id}</h2>
      {error && <div className="admin-alerta error">{error}</div>}
      {historia ? <Datos datos={historia} /> : !error && <p>Cargando...</p>}
    </div>
  );
}

function DetallePaciente({ id, onVolver, onAbrirHistoria }) {
  const [datos, setDatos] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => {
    get(`pacientes/${id}`).then((r) => setDatos(r.data))
      .catch((err) => setError(mensajeDeError(err, 'No se pudo cargar el paciente.')));
  }, [id]);
  return (
    <div className="admin-panel">
      <button type="button" className="admin-btn" onClick={onVolver}>← Volver</button>
      <h2>Paciente #{id}</h2>
      {error && <div className="admin-alerta error">{error}</div>}
      {datos && (
        <>
          <Datos datos={datos.paciente} />
          <h3>Citas</h3>
          <Tabla columnas={colCitas} filas={datos.citas} />
          <h3>Historias clínicas</h3>
          <Tabla columnas={colHistorias} filas={datos.historias} onAbrir={(h) => onAbrirHistoria(h.id)} />
        </>
      )}
    </div>
  );
}

function Pacientes({ usuarios, onAbrirPaciente }) {
  const [filtros, setFiltros] = useState({ q: '', usuarioId: '' });
  const { resultado, cargando, error, setPagina } = useListado('pacientes', filtros);
  return (
    <>
      <div className="admin-filtros">
        <label>Buscar<input type="search" placeholder="Nombre, apellido, email o CI" value={filtros.q}
          onChange={(e) => setFiltros({ ...filtros, q: e.target.value })} /></label>
        <SelectorUsuario usuarios={usuarios} valor={filtros.usuarioId}
          onCambiar={(v) => setFiltros({ ...filtros, usuarioId: v })} />
      </div>
      {error && <div className="admin-alerta error">{error}</div>}
      <Tabla cargando={cargando} filas={resultado?.contenido || []} onAbrir={(p) => onAbrirPaciente(p.id)} columnas={[
        { titulo: 'CI', valor: (p) => p.ci },
        { titulo: 'Nombre', valor: (p) => p.nombre },
        { titulo: 'Apellido', valor: (p) => p.apellido },
        { titulo: 'Email', valor: (p) => p.email },
        { titulo: 'WhatsApp', valor: (p) => p.whatsapp },
      ]} />
      <Paginador pagina={resultado} onCambiar={setPagina} />
    </>
  );
}

function Citas({ usuarios, onAbrirHistoria }) {
  const [filtros, setFiltros] = useState({ usuarioId: '', pacienteId: '', desde: '', hasta: '', estado: '' });
  const [abierta, setAbierta] = useState(null);
  const { resultado, cargando, error, setPagina } = useListado('citas', filtros);
  if (abierta) {
    return (
      <div className="admin-panel">
        <button type="button" className="admin-btn" onClick={() => setAbierta(null)}>← Volver</button>
        <h2>Cita #{abierta.id}</h2>
        <Datos datos={abierta} />
        {abierta.historiaId && (
          <button type="button" className="admin-btn" onClick={() => onAbrirHistoria(abierta.historiaId)}>
            Ver historia clínica
          </button>
        )}
      </div>
    );
  }
  return (
    <>
      <div className="admin-filtros">
        <SelectorUsuario usuarios={usuarios} valor={filtros.usuarioId}
          onCambiar={(v) => setFiltros({ ...filtros, usuarioId: v })} />
        <label>Id de paciente<input type="number" min="1" value={filtros.pacienteId}
          onChange={(e) => setFiltros({ ...filtros, pacienteId: e.target.value })} /></label>
        <label>Desde<input type="date" value={filtros.desde}
          onChange={(e) => setFiltros({ ...filtros, desde: e.target.value })} /></label>
        <label>Hasta<input type="date" value={filtros.hasta}
          onChange={(e) => setFiltros({ ...filtros, hasta: e.target.value })} /></label>
        <label>Estado
          <select value={filtros.estado} onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })}>
            <option value="">Todas</option>
            <option value="PROXIMA">Próximas</option>
            <option value="PASADA">Pasadas</option>
          </select>
        </label>
      </div>
      {error && <div className="admin-alerta error">{error}</div>}
      <Tabla cargando={cargando} filas={resultado?.contenido || []} onAbrir={setAbierta} columnas={colCitas} />
      <Paginador pagina={resultado} onCambiar={setPagina} />
    </>
  );
}

function Historias({ usuarios, onAbrirHistoria }) {
  const [filtros, setFiltros] = useState({ pacienteId: '', citaId: '', usuarioId: '' });
  const { resultado, cargando, error, setPagina } = useListado('historias', filtros);
  return (
    <>
      <div className="admin-filtros">
        <label>Id de paciente<input type="number" min="1" value={filtros.pacienteId}
          onChange={(e) => setFiltros({ ...filtros, pacienteId: e.target.value })} /></label>
        <label>Id de cita<input type="number" min="1" value={filtros.citaId}
          onChange={(e) => setFiltros({ ...filtros, citaId: e.target.value })} /></label>
        <SelectorUsuario usuarios={usuarios} valor={filtros.usuarioId}
          onCambiar={(v) => setFiltros({ ...filtros, usuarioId: v })} />
      </div>
      {error && <div className="admin-alerta error">{error}</div>}
      <Tabla cargando={cargando} filas={resultado?.contenido || []} onAbrir={(h) => onAbrirHistoria(h.id)}
        columnas={colHistorias} />
      <Paginador pagina={resultado} onCambiar={setPagina} />
    </>
  );
}

function Actividad({ usuarios, onAbrirHistoria }) {
  const [abierto, setAbierto] = useState(null);
  const [detalle, setDetalle] = useState(null);
  useEffect(() => {
    if (!abierto) return;
    setDetalle(null);
    get(`actividad/${abierto}`).then((r) => setDetalle(r.data)).catch(() => setDetalle(false));
  }, [abierto]);
  if (abierto) {
    return (
      <div className="admin-panel">
        <button type="button" className="admin-btn" onClick={() => setAbierto(null)}>← Volver</button>
        {detalle === false && <div className="admin-alerta error">No se pudo cargar la actividad.</div>}
        {detalle && (
          <>
            <h2>{detalle.usuario.name}</h2>
            <Datos datos={detalle.usuario} />
            <h3>Últimas citas</h3>
            <Tabla columnas={colCitas} filas={detalle.ultimasCitas} />
            <h3>Últimas historias clínicas</h3>
            <Tabla columnas={colHistorias} filas={detalle.ultimasHistorias} onAbrir={(h) => onAbrirHistoria(h.id)} />
          </>
        )}
      </div>
    );
  }
  return (
    <Tabla filas={usuarios} onAbrir={(u) => setAbierto(u.usuarioId)} columnas={[
      { titulo: 'Nombre', valor: (u) => u.name },
      { titulo: 'Email', valor: (u) => u.email },
      { titulo: 'Rol', valor: (u) => u.rol },
      { titulo: 'Estado', valor: (u) => u.estado },
      { titulo: 'Pacientes', valor: (u) => u.pacientes },
      { titulo: 'Citas', valor: (u) => u.citas },
      { titulo: 'Historias', valor: (u) => u.historias },
      { titulo: 'Último login', valor: (u) => formatearFecha(u.ultimoLogin, true) },
    ]} />
  );
}

function Auditoria({ usuarios }) {
  const [filtros, setFiltros] = useState({ desde: '', hasta: '', adminId: '' });
  const { resultado, cargando, error, setPagina } = useListado('auditoria', filtros);
  return (
    <>
      <div className="admin-filtros">
        <label>Desde<input type="date" value={filtros.desde}
          onChange={(e) => setFiltros({ ...filtros, desde: e.target.value })} /></label>
        <label>Hasta<input type="date" value={filtros.hasta}
          onChange={(e) => setFiltros({ ...filtros, hasta: e.target.value })} /></label>
        <SelectorUsuario usuarios={usuarios} valor={filtros.adminId} etiqueta="Administrador" soloAdmins
          onCambiar={(v) => setFiltros({ ...filtros, adminId: v })} />
      </div>
      {error && <div className="admin-alerta error">{error}</div>}
      <Tabla cargando={cargando} filas={resultado?.contenido || []} columnas={[
        { titulo: 'Fecha y hora', valor: (a) => formatearFecha(a.fechaHora, true) },
        { titulo: 'Administrador', valor: (a) => a.adminEmail },
        { titulo: 'Tipo de dato', valor: (a) => (a.tipoDato === 'PACIENTE' ? 'Paciente' : 'Historia clínica') },
        { titulo: 'Id consultado', valor: (a) => a.recursoId },
      ]} />
      <Paginador pagina={resultado} onCambiar={setPagina} />
    </>
  );
}

export default function AdminSupervision() {
  const [pestana, setPestana] = useState('pacientes');
  const [usuarios, setUsuarios] = useState([]);
  const [paciente, setPaciente] = useState(null);
  const [historia, setHistoria] = useState(null);

  const cargarUsuarios = useCallback(() => {
    get('actividad').then((r) => setUsuarios(r.data)).catch(() => setUsuarios([]));
  }, []);
  useEffect(cargarUsuarios, [cargarUsuarios]);

  const cambiarPestana = (id) => {
    setPestana(id);
    setPaciente(null);
    setHistoria(null);
  };

  let contenido;
  if (historia) {
    contenido = <DetalleHistoria id={historia} onVolver={() => setHistoria(null)} />;
  } else if (paciente) {
    contenido = <DetallePaciente id={paciente} onVolver={() => setPaciente(null)} onAbrirHistoria={setHistoria} />;
  } else if (pestana === 'pacientes') {
    contenido = <Pacientes usuarios={usuarios} onAbrirPaciente={setPaciente} />;
  } else if (pestana === 'citas') {
    contenido = <Citas usuarios={usuarios} onAbrirHistoria={setHistoria} />;
  } else if (pestana === 'historias') {
    contenido = <Historias usuarios={usuarios} onAbrirHistoria={setHistoria} />;
  } else if (pestana === 'actividad') {
    contenido = <Actividad usuarios={usuarios} onAbrirHistoria={setHistoria} />;
  } else {
    contenido = <Auditoria usuarios={usuarios} />;
  }

  return (
    <section className="admin-solo-lectura">
      <div className="admin-titulo">
        <h1>Supervisión</h1>
        <span className="admin-etiqueta-lectura" role="note">Solo lectura</span>
      </div>
      <p className="admin-nota">
        Vista global de todos los usuarios para controlar o resolver inconvenientes. No se puede modificar nada.
        Abrir el detalle de un paciente o de una historia clínica queda registrado en la auditoría.
      </p>
      <Resumen />
      <div className="admin-pestanas" role="tablist">
        {PESTANAS.map((p) => (
          <button key={p.id} type="button" role="tab" aria-selected={pestana === p.id}
            className={pestana === p.id ? 'activo' : ''} onClick={() => cambiarPestana(p.id)}>
            {p.etiqueta}
          </button>
        ))}
      </div>
      {contenido}
    </section>
  );
}
