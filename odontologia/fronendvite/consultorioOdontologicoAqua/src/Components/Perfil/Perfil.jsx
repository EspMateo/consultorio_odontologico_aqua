import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import Loader from '../Loader';
import './Perfil.css';
import BotonIntroduccion from '../Introduccion/Introduccion';
import { PASOS_PERFIL } from '../Introduccion/pasos';

const formatearFecha = (valor) => {
  if (!valor) return '—';
  const fecha = new Date(valor);
  if (Number.isNaN(fecha.getTime())) return '—';
  return fecha.toLocaleString('es-UY', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  });
};

/**
 * "Mi perfil" del usuario logueado (USER o ADMIN): ver los datos de la cuenta,
 * cambiar el nombre y acceder al cambio de contraseña.
 */
export default function Perfil() {
  const navigate = useNavigate();
  const [perfil, setPerfil] = useState(null);
  const [nombre, setNombre] = useState('');
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');
  const [exito, setExito] = useState('');

  useEffect(() => {
    axios.get(buildApiUrl('perfil'))
      .then((res) => {
        setPerfil(res.data);
        setNombre(res.data.name || '');
      })
      .catch(() => setError('No se pudieron cargar los datos del perfil.'))
      .finally(() => setCargando(false));
  }, []);

  const guardar = async (e) => {
    e.preventDefault();
    setError('');
    setExito('');
    if (!nombre.trim()) {
      setError('El nombre es obligatorio.');
      return;
    }
    setGuardando(true);
    try {
      const res = await axios.put(buildApiUrl('perfil'), { name: nombre.trim() });
      setPerfil(res.data);
      setNombre(res.data.name || '');
      localStorage.setItem('userName', res.data.name || '');
      window.dispatchEvent(new Event('perfil-actualizado'));
    } catch (err) {
      setError(typeof err.response?.data === 'string' ? err.response.data : 'No se pudieron guardar los cambios.');
    } finally {
      setGuardando(false);
    }
  };

  if (cargando) return <Loader mensaje="Cargando perfil..." />;

  const sinCambios = !perfil || nombre.trim() === (perfil.name || '');

  return (
    <div className="perfil">
      <div className="perfil-encabezado">
        <div className="titulo-con-intro">
          <h1>Mi perfil</h1>
          <BotonIntroduccion pasos={PASOS_PERFIL} />
        </div>
      </div>

      {perfil && (
        <>
          <section className="perfil-seccion">
            <h2>Datos de la cuenta</h2>
            <form onSubmit={guardar} className="perfil-form">
              <label className="perfil-campo">
                <span>Nombre</span>
                <input type="text" value={nombre} maxLength={100}
                  onChange={(e) => { setNombre(e.target.value); setExito(''); }} />
              </label>
              <label className="perfil-campo">
                <span>Correo electrónico</span>
                <input type="email" value={perfil.email} disabled />
              </label>
              <div className="perfil-datos">
                <div><span>Rol</span><strong>{perfil.rol === 'ADMIN' ? 'Administrador' : 'Odontólogo'}</strong></div>
                <div><span>Cuenta creada</span><strong>{formatearFecha(perfil.creadoEn)}</strong></div>
                <div><span>Último ingreso</span><strong>{formatearFecha(perfil.ultimoLogin)}</strong></div>
              </div>
              {error && <div className="perfil-mensaje error">{error}</div>}
              {exito && <div className="perfil-mensaje exito">{exito}</div>}
              <div className="perfil-acciones">
                <button type="submit" className="perfil-btn primario" disabled={guardando || sinCambios}>
                  {guardando ? 'Guardando...' : 'Guardar cambios'}
                </button>
              </div>
            </form>
          </section>

          <section className="perfil-seccion">
            <h2>Seguridad</h2>
            <div className="perfil-fila">
              <div>
                <strong>Contraseña</strong>
                <p>Al cambiarla se cierran tus otras sesiones abiertas.</p>
              </div>
              <button type="button" className="perfil-btn" onClick={() => navigate('/cambiar-password')}>
                Cambiar contraseña
              </button>
            </div>
          </section>
        </>
      )}
      {!perfil && error && <div className="perfil-mensaje error">{error}</div>}
    </div>
  );
}
