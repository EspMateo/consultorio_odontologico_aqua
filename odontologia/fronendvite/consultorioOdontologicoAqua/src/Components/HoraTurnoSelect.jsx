import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../config';

/**
 * Selector de hora que solo ofrece los turnos libres del día según los
 * horarios de atención: un turno ocupado (cada cita ocupa 30 min) no aparece.
 * Al editar una cita, excluirCitaId hace que su propio turno siga disponible.
 */
function HoraTurnoSelect({ fecha, value, onChange, name = 'hora', excluirCitaId, className, required }) {
  const [turnos, setTurnos] = useState([]);
  const [cargando, setCargando] = useState(false);

  useEffect(() => {
    if (!fecha) {
      setTurnos([]);
      return undefined;
    }
    let cancelado = false;
    setCargando(true);
    const params = { fecha };
    if (excluirCitaId) params.excluirCitaId = excluirCitaId;
    axios.get(buildApiUrl('citas/disponibles'), { params })
      .then((res) => { if (!cancelado) setTurnos(Array.isArray(res.data) ? res.data : []); })
      .catch(() => { if (!cancelado) setTurnos([]); })
      .finally(() => { if (!cancelado) setCargando(false); });
    return () => { cancelado = true; };
  }, [fecha, excluirCitaId]);

  const actual = value ? value.slice(0, 5) : '';
  const opciones = turnos.map((t) => t.slice(0, 5));
  // La hora que ya tenía la cita, aunque no coincida con un turno de la grilla
  if (actual && !opciones.includes(actual) && excluirCitaId) opciones.unshift(actual);

  let placeholder = 'Seleccione un horario';
  if (!fecha) placeholder = 'Primero elegí la fecha';
  else if (cargando) placeholder = 'Buscando turnos libres...';
  else if (opciones.length === 0) placeholder = 'No hay turnos libres ese día';

  return (
    <select
      name={name}
      value={opciones.includes(actual) ? actual : ''}
      onChange={onChange}
      className={className}
      required={required}
      disabled={!fecha || cargando || opciones.length === 0}
    >
      <option value="">{placeholder}</option>
      {opciones.map((t) => (
        <option key={t} value={t}>{t}</option>
      ))}
    </select>
  );
}

export default HoraTurnoSelect;
