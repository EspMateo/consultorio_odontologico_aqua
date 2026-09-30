import React, { useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl, esAdmin } from '../../config';
import Loader from '../Loader';
import './SolicitudesRegistro.css';

const formatearFecha = (iso) => {
  const fecha = new Date(iso);
  return Number.isNaN(fecha.getTime())
    ? iso
    : fecha.toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' });
};

/**
 * Panel del administrador: cuentas que ya validaron su email y esperan
 * aprobación. Al aprobar se crea el usuario; al rechazar se descarta.
 */
export default function SolicitudesRegistro() {
  const [solicitudes, setSolicitudes] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [procesando, setProcesando] = useState(null);
  const [error, setError] = useState('');

  const cargar = async () => {
    setError('');
    try {
      const res = await axios.get(buildApiUrl('admin/registros'));
      setSolicitudes(res.data);
    } catch {
      setError('No se pudieron cargar las solicitudes.');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    if (esAdmin()) cargar();
  }, []);

  if (!esAdmin()) {
    return <Navigate to="/dashboard" replace />;
  }

  const decidir = async (solicitud, accion) => {
    if (accion === 'rechazar' && !window.confirm(`¿Rechazar la solicitud de ${solicitud.email}?`)) {
      return;
    }
    setProcesando(solicitud.id);
    setError('');
    try {
      await axios.post(buildApiUrl(`admin/registros/${solicitud.id}/${accion}`));
      setSolicitudes((lista) => lista.filter((s) => s.id !== solicitud.id));
    } catch (err) {
      setError(typeof err.response?.data === 'string' ? err.response.data : 'No se pudo completar la acción.');
      cargar();
    } finally {
      setProcesando(null);
    }
  };

  return (
    <div className="solicitudes-container">
      <div className="solicitudes-header">
        <div>
          <h2>Solicitudes de cuenta</h2>
          <p>Personas que ya validaron su email y esperan tu aprobación para entrar al sistema.</p>
        </div>
        <button className="solicitudes-refrescar" onClick={() => { setCargando(true); cargar(); }}>
          Actualizar
        </button>
      </div>

      {error && <div className="solicitudes-error">{error}</div>}

      {cargando ? (
        <Loader mensaje="Cargando solicitudes..." />
      ) : solicitudes.length === 0 ? (
        <div className="solicitudes-vacio">No hay solicitudes pendientes.</div>
      ) : (
        <table className="solicitudes-tabla">
          <thead>
            <tr>
              <th>Nombre</th>
              <th>Email</th>
              <th>Solicitada</th>
              <th aria-label="Acciones" />
            </tr>
          </thead>
          <tbody>
            {solicitudes.map((s) => (
              <tr key={s.id}>
                <td>{s.name}</td>
                <td>{s.email}</td>
                <td>{formatearFecha(s.creado)}</td>
                <td className="solicitudes-acciones">
                  <button className="btn-aprobar" disabled={procesando === s.id}
                    onClick={() => decidir(s, 'aprobar')}>
                    Aprobar
                  </button>
                  <button className="btn-rechazar" disabled={procesando === s.id}
                    onClick={() => decidir(s, 'rechazar')}>
                    Rechazar
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
