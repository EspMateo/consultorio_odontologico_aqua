import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import Loader from '../Loader';
import './HorariosAtencion.css';

const DIAS = [
  { valor: 'MONDAY', nombre: 'Lunes' },
  { valor: 'TUESDAY', nombre: 'Martes' },
  { valor: 'WEDNESDAY', nombre: 'Miércoles' },
  { valor: 'THURSDAY', nombre: 'Jueves' },
  { valor: 'FRIDAY', nombre: 'Viernes' },
  { valor: 'SATURDAY', nombre: 'Sábado' },
  { valor: 'SUNDAY', nombre: 'Domingo' },
];

const nombreDia = (valor) => DIAS.find((d) => d.valor === valor)?.nombre || valor;
const hhmm = (hora) => (hora || '').slice(0, 5);

const FORM_INICIAL = { diaSemana: 'MONDAY', horaInicio: '09:00', horaFin: '13:00', duracionMinutos: 30 };

/**
 * Horarios de atención del doctor logueado. Con estos horarios el bot de
 * WhatsApp calcula los turnos libres que le ofrece a los pacientes.
 */
export default function HorariosAtencion() {
  const [horarios, setHorarios] = useState([]);
  const [form, setForm] = useState(FORM_INICIAL);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');

  const cargar = async () => {
    setError('');
    try {
      const res = await axios.get(buildApiUrl('horarios'));
      setHorarios(res.data);
    } catch {
      setError('No se pudieron cargar los horarios.');
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargar();
  }, []);

  const mensajeDeError = (err, porDefecto) => {
    const data = err.response?.data;
    if (typeof data === 'string' && data) return data;
    if (data?.detalles) return Object.values(data.detalles).join('. ');
    return porDefecto;
  };

  const agregar = async (e) => {
    e.preventDefault();
    setGuardando(true);
    setError('');
    try {
      await axios.post(buildApiUrl('horarios'), {
        ...form,
        duracionMinutos: Number(form.duracionMinutos),
      });
      await cargar();
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo guardar el horario.'));
    } finally {
      setGuardando(false);
    }
  };

  const eliminar = async (horario) => {
    if (!window.confirm(`¿Eliminar ${nombreDia(horario.diaSemana)} ${hhmm(horario.horaInicio)}-${hhmm(horario.horaFin)}?`)) {
      return;
    }
    setError('');
    try {
      await axios.delete(buildApiUrl(`horarios/${horario.id}`));
      setHorarios((lista) => lista.filter((h) => h.id !== horario.id));
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo eliminar el horario.'));
    }
  };

  const cambiar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }));

  return (
    <div className="horarios-container">
      <div className="horarios-header">
        <h2>Horarios de atención</h2>
        <p>
          Los turnos que ofrece el bot de WhatsApp salen de estos horarios, descontando las citas que ya
          tenés agendadas.
        </p>
      </div>

      {error && <div className="horarios-error">{error}</div>}

      <form className="horarios-form" onSubmit={agregar}>
        <label>
          Día
          <select value={form.diaSemana} onChange={cambiar('diaSemana')}>
            {DIAS.map((d) => (
              <option key={d.valor} value={d.valor}>{d.nombre}</option>
            ))}
          </select>
        </label>
        <label>
          Desde
          <input type="time" value={form.horaInicio} onChange={cambiar('horaInicio')} required />
        </label>
        <label>
          Hasta
          <input type="time" value={form.horaFin} onChange={cambiar('horaFin')} required />
        </label>
        <label>
          Turno (min)
          <input type="number" min="10" max="240" step="5" value={form.duracionMinutos}
            onChange={cambiar('duracionMinutos')} required />
        </label>
        <button type="submit" className="horarios-agregar" disabled={guardando}>
          {guardando ? 'Guardando...' : 'Agregar'}
        </button>
      </form>

      {cargando ? (
        <Loader mensaje="Cargando horarios..." />
      ) : horarios.length === 0 ? (
        <div className="horarios-vacio">
          Todavía no cargaste horarios: el bot de WhatsApp no va a ofrecer turnos con vos.
        </div>
      ) : (
        <table className="horarios-tabla">
          <thead>
            <tr>
              <th>Día</th>
              <th>Horario</th>
              <th>Turnos de</th>
              <th aria-label="Acciones" />
            </tr>
          </thead>
          <tbody>
            {horarios.map((h) => (
              <tr key={h.id}>
                <td>{nombreDia(h.diaSemana)}</td>
                <td>{hhmm(h.horaInicio)} a {hhmm(h.horaFin)}</td>
                <td>{h.duracionMinutos} min</td>
                <td className="horarios-acciones">
                  <button className="horarios-eliminar" onClick={() => eliminar(h)}>Eliminar</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
