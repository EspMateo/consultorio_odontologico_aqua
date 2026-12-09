import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import { formatearFecha, mensajeDeError } from './adminUtils';
import BotonIntroduccion from '../Introduccion/Introduccion';
import { PASOS_ADMIN_USUARIOS } from '../Introduccion/pasos';

const ESTADOS = [
  { valor: '', etiqueta: 'Todos' },
  { valor: 'PENDIENTE', etiqueta: 'Pendientes de aprobación' },
  { valor: 'ACTIVO', etiqueta: 'Activos' },
  { valor: 'INACTIVO', etiqueta: 'Inactivos' },
];

const FORM_VACIO = { id: null, name: '', email: '', rol: 'USER' };

/**
 * Gestión de cuentas: aprobar/rechazar registros, alta manual, edición,
 * baja lógica, reactivación y reseteo de contraseña.
 */
export default function AdminUsuarios() {
  const [estado, setEstado] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [filas, setFilas] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [procesando, setProcesando] = useState(null);
  const [error, setError] = useState('');
  const [aviso, setAviso] = useState('');
  const [form, setForm] = useState(null);
  const miId = Number(localStorage.getItem('userId'));

  const cargar = useCallback(async () => {
    setCargando(true);
    setError('');
    try {
      const res = await axios.get(buildApiUrl('admin/usuarios'), { params: { estado: estado || undefined, q: busqueda || undefined } });
      setFilas(res.data);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudieron cargar los usuarios.'));
    } finally {
      setCargando(false);
    }
  }, [estado, busqueda]);

  useEffect(() => {
    const t = setTimeout(cargar, 250);
    return () => clearTimeout(t);
  }, [cargar]);

  const ejecutar = async (fila, accion, { confirmar, exito }) => {
    if (confirmar && !window.confirm(confirmar)) return;
    setProcesando(`${fila.tipo}-${fila.id}`);
    setError('');
    setAviso('');
    try {
      const ruta = fila.tipo === 'REGISTRO'
        ? `admin/registros/${fila.id}/${accion}`
        : `admin/usuarios/${fila.id}/${accion}`;
      await axios.post(buildApiUrl(ruta));
      if (exito) setAviso(exito);
      await cargar();
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo completar la acción.'));
    } finally {
      setProcesando(null);
    }
  };

  const guardarForm = async (e) => {
    e.preventDefault();
    setError('');
    setAviso('');
    try {
      const datos = { name: form.name, email: form.email, rol: form.rol };
      if (form.id) {
        await axios.put(buildApiUrl(`admin/usuarios/${form.id}`), datos);
        setAviso('Usuario actualizado.');
      } else {
        await axios.post(buildApiUrl('admin/usuarios'), datos);
        setAviso('Usuario creado. Le enviamos por mail una contraseña temporal.');
      }
      setForm(null);
      await cargar();
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo guardar el usuario.'));
    }
  };

  const acciones = (fila) => {
    const ocupado = procesando === `${fila.tipo}-${fila.id}`;
    if (fila.tipo === 'REGISTRO') {
      return (
        <>
          <button type="button" className="admin-btn primario" disabled={ocupado}
            onClick={() => ejecutar(fila, 'aprobar', {})}>
            Aprobar
          </button>
          <button type="button" className="admin-btn peligro" disabled={ocupado}
            onClick={() => ejecutar(fila, 'rechazar', {
              confirmar: `¿Rechazar la solicitud de ${fila.email}?`,
            })}>
            Rechazar
          </button>
        </>
      );
    }
    const soyYo = fila.id === miId;
    return (
      <>
        <button type="button" className="admin-btn" disabled={ocupado}
          onClick={() => setForm({ id: fila.id, name: fila.name, email: fila.email, rol: fila.rol })}>
          Editar
        </button>
        {fila.estado === 'ACTIVO' ? (
          <button type="button" className="admin-btn peligro" disabled={ocupado || soyYo}
            title={soyYo ? 'No podés darte de baja a vos mismo' : undefined}
            onClick={() => ejecutar(fila, 'baja', {
              confirmar: `¿Dar de baja a ${fila.email}? No va a poder iniciar sesión y se cierran sus sesiones. `
                + 'Sus citas e historias clínicas se conservan.',
            })}>
            Dar de baja
          </button>
        ) : (
          <button type="button" className="admin-btn" disabled={ocupado}
            onClick={() => ejecutar(fila, 'reactivar', {})}>
            Reactivar
          </button>
        )}
        <button type="button" className="admin-btn" disabled={ocupado}
          onClick={() => ejecutar(fila, 'resetear-password', {
            confirmar: `¿Resetear la contraseña de ${fila.email}? Se le envía una temporal por mail y se cierran sus sesiones.`,
            exito: 'Contraseña reseteada. Le enviamos una temporal por mail.',
          })}>
          Resetear contraseña
        </button>
      </>
    );
  };

  return (
    <section>
      <div className="admin-titulo">
        <div className="titulo-con-intro">
          <h1>Usuarios</h1>
          <BotonIntroduccion pasos={PASOS_ADMIN_USUARIOS} />
        </div>
        <button type="button" className="admin-btn primario" onClick={() => setForm({ ...FORM_VACIO })}>
          Nuevo usuario
        </button>
      </div>

      <div className="admin-filtros">
        <div className="admin-pestanas" role="tablist">
          {ESTADOS.map((e) => (
            <button key={e.valor} type="button" role="tab" aria-selected={estado === e.valor}
              className={estado === e.valor ? 'activo' : ''} onClick={() => setEstado(e.valor)}>
              {e.etiqueta}
            </button>
          ))}
        </div>
        <input type="search" placeholder="Buscar por nombre o email" value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)} aria-label="Buscar usuarios" />
      </div>

      {error && <div className="admin-alerta error">{error}</div>}
      {aviso && <div className="admin-alerta ok">{aviso}</div>}

      {form && (
        <form className="admin-panel" onSubmit={guardarForm}>
          <h2>{form.id ? 'Editar usuario' : 'Nuevo usuario'}</h2>
          <div className="admin-form-grid">
            <label>Nombre
              <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={100} />
            </label>
            <label>Email
              <input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
            </label>
            <label>Rol
              <select value={form.rol} onChange={(e) => setForm({ ...form, rol: e.target.value })}
                disabled={form.id === miId}>
                <option value="USER">Usuario (consultorio)</option>
                <option value="ADMIN">Administrador</option>
              </select>
            </label>
          </div>
          {!form.id && <p className="admin-nota">Se le envía por mail una contraseña temporal que tiene que cambiar al entrar.</p>}
          <div className="admin-acciones">
            <button type="submit" className="admin-btn primario">Guardar</button>
            <button type="button" className="admin-btn" onClick={() => setForm(null)}>Cancelar</button>
          </div>
        </form>
      )}

      <div className="admin-tabla-wrap">
        <table className="admin-tabla">
          <thead>
            <tr><th>Nombre</th><th>Email</th><th>Rol</th><th>Estado</th><th>Fecha de alta</th><th>Acciones</th></tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr><td colSpan={6} className="admin-vacio">Cargando...</td></tr>
            ) : filas.length === 0 ? (
              <tr><td colSpan={6} className="admin-vacio">No hay usuarios con estos filtros.</td></tr>
            ) : filas.map((fila) => (
              <tr key={`${fila.tipo}-${fila.id}`}>
                <td>{fila.name}{fila.id === miId && fila.tipo === 'USUARIO' ? ' (vos)' : ''}</td>
                <td>{fila.email}</td>
                <td>{fila.rol === 'ADMIN' ? 'Administrador' : fila.rol === 'USER' ? 'Usuario' : '—'}</td>
                <td><span className={`admin-estado ${fila.estado.toLowerCase()}`}>{fila.estado}</span>
                  {fila.debeCambiarPassword && <span className="admin-nota"> · contraseña temporal</span>}</td>
                <td>{formatearFecha(fila.fechaAlta)}</td>
                <td className="admin-celda-acciones">{acciones(fila)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
