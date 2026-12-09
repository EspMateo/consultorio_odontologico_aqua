import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import { nombreArea } from './areasTrabajadas';
import './HistorialHistorias.css';

const formatearFecha = (fecha) => {
  if (!fecha) return '';
  const [a, m, d] = String(fecha).slice(0, 10).split('-');
  return `${d}/${m}/${a}`;
};

// Fecha de la consulta; las historias viejas sin cita usan la de creación
const fechaDe = (h) => h.citaFecha || String(h.fechaCreacion || '').slice(0, 10);
const horaDe = (h) => h.citaHora || String(h.fechaCreacion || '').slice(11, 16);

// Datos que se muestran al ampliar una historia, solo si tienen contenido
const DETALLES = [
  ['motivoConsulta', 'Motivo de consulta'],
  ['trabajoRealizado', 'Trabajo realizado'],
  ['enfermedadesActuales', 'Enfermedades'],
  ['medicamentos', 'Medicamentos'],
  ['alergias', 'Alergias'],
  ['antecedentesFamiliares', 'Antecedentes'],
  ['observacionesHigienicas', 'Observaciones de higiene'],
  ['apreciacionGeneral', 'Apreciación general'],
  ['apreciacionGeneralDetalle', 'Detalle de la apreciación'],
  ['examenRegional', 'Examen regional'],
  ['examenRegionalDetalle', 'Detalle del examen regional'],
  ['examenLocal', 'Examen local'],
];

/**
 * Historial de todas las historias clínicas del paciente: fecha, qué se le hizo
 * y qué áreas tuvieron cambios guardados ese día. Tocar una fila amplía el
 * detalle; "Ver" la abre en el formulario; tocar un área abre esa pestaña en
 * esa fecha (onArea). `recargar` cambia cuando se guarda una historia.
 */
export default function HistorialHistorias({ pacienteId, recargar, actualId, onVer, onArea }) {
  const [historias, setHistorias] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [abierta, setAbierta] = useState(null);

  useEffect(() => {
    let cancelado = false;
    setCargando(true);
    axios.get(buildApiUrl(`historia-clinica/paciente/${pacienteId}/todas`))
      .then((res) => {
        if (cancelado) return;
        const lista = Array.isArray(res.data) ? res.data : [];
        lista.sort((a, b) => `${fechaDe(b)} ${horaDe(b)}`.localeCompare(`${fechaDe(a)} ${horaDe(a)}`));
        setHistorias(lista);
        setError('');
      })
      .catch(() => { if (!cancelado) setError('No se pudo cargar el historial.'); })
      .finally(() => { if (!cancelado) setCargando(false); });
    return () => { cancelado = true; };
  }, [pacienteId, recargar]);

  const alternar = (id) => setAbierta((actual) => (actual === id ? null : id));

  return (
    <div className="section historial" id="hc-historial">
      <h3>Historial</h3>
      {error && <div className="historial-error">{error}</div>}
      {cargando ? (
        <p className="historial-vacio">Cargando historial...</p>
      ) : historias.length === 0 ? (
        <p className="historial-vacio">Todavía no hay historias guardadas.</p>
      ) : (
        <div className="historial-tabla-contenedor">
          <table className="historial-tabla">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Trabajo realizado</th>
                <th>Áreas</th>
                <th>Profesional</th>
                <th aria-label="Acciones" />
              </tr>
            </thead>
            <tbody>
              {historias.map((h) => {
                const areas = h.areasTrabajadas || [];
                const ampliada = abierta === h.id;
                return (
                  <React.Fragment key={h.id}>
                    <tr
                      className={`historial-fila${ampliada ? ' ampliada' : ''}${h.id === actualId ? ' actual' : ''}`}
                      onClick={() => alternar(h.id)}
                      tabIndex={0}
                      aria-expanded={ampliada}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); alternar(h.id); }
                      }}
                    >
                      <td className="historial-fecha" data-label="Fecha">
                        {formatearFecha(fechaDe(h))} <small>{horaDe(h)}</small>
                      </td>
                      <td className="historial-trabajo" data-label="Trabajo realizado">
                        {h.trabajoRealizado
                          ? <div className="historial-trabajo-texto">{h.trabajoRealizado}</div>
                          : <span className="historial-sin-dato">Sin detallar</span>}
                      </td>
                      <td data-label="Áreas">
                        {areas.length
                          ? (
                            <span className="historial-areas">
                              {areas.map((a) => (
                                <button
                                  key={a}
                                  type="button"
                                  title={`Abrir ${nombreArea(a)} del ${formatearFecha(fechaDe(h))}`}
                                  onClick={(e) => { e.stopPropagation(); onArea(a, fechaDe(h), h); }}
                                >
                                  {nombreArea(a)}
                                </button>
                              ))}
                            </span>
                          )
                          : <span className="historial-sin-dato">-</span>}
                      </td>
                      <td data-label="Profesional">{h.usuarioNombre && h.usuarioNombre !== 'no name' ? h.usuarioNombre : '-'}</td>
                      <td className="historial-acciones">
                        <button
                          type="button"
                          className="historial-btn-ver"
                          onClick={(e) => { e.stopPropagation(); onVer(h); }}
                        >
                          Ver
                        </button>
                      </td>
                    </tr>
                    {ampliada && (
                      <tr className="historial-detalle">
                        <td colSpan={5}>
                          <dl>
                            {DETALLES.filter(([campo]) => h[campo] && String(h[campo]).trim()).map(([campo, etiqueta]) => (
                              <div key={campo}>
                                <dt>{etiqueta}</dt>
                                <dd>{h[campo]}</dd>
                              </div>
                            ))}
                          </dl>
                        </td>
                      </tr>
                    )}
                  </React.Fragment>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
