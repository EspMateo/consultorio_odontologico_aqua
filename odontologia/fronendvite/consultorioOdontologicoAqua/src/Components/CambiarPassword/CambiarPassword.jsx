import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl, guardarSesion, borrarSesionLocal, rutaInicio, debeCambiarPassword } from '../../config';
import PasswordInput from '../PasswordInput';
import '../styles/Login.css';

/**
 * Cambio de contraseña del usuario logueado. Dos modos:
 * - obligatorio: después de un alta manual o un reseteo del admin (contraseña temporal por mail);
 * - voluntario: "Cambiar mi contraseña" desde el menú.
 */
export default function CambiarPassword() {
  const navigate = useNavigate();
  const obligatorio = debeCambiarPassword();
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const [repetida, setRepetida] = useState('');
  const [error, setError] = useState('');
  const [guardando, setGuardando] = useState(false);
  const [listo, setListo] = useState(false);

  const guardar = async (e) => {
    e.preventDefault();
    setError('');
    if (nueva.length < 8) {
      setError('La contraseña nueva debe tener al menos 8 caracteres.');
      return;
    }
    if (nueva !== repetida) {
      setError('Las contraseñas nuevas no coinciden.');
      return;
    }
    setGuardando(true);
    try {
      const res = await axios.post(buildApiUrl('auth/cambiar-password'), { actual, nueva });
      guardarSesion(res.data);
      if (obligatorio) {
        navigate(rutaInicio(), { replace: true });
      } else {
        setListo(true);
        setTimeout(() => navigate(rutaInicio(), { replace: true }), 1500);
      }
    } catch (err) {
      setError(typeof err.response?.data === 'string' ? err.response.data : 'No se pudo cambiar la contraseña.');
    } finally {
      setGuardando(false);
    }
  };

  const salir = () => {
    borrarSesionLocal();
    navigate('/', { replace: true });
  };

  return (
    <div className="login-page">
      <div className="login-container">
        <form className="login-form" onSubmit={guardar}>
          <h2>{obligatorio ? 'Elegí una contraseña nueva' : 'Cambiar mi contraseña'}</h2>
          <p>
            {obligatorio
              ? 'Estás usando una contraseña temporal. Para continuar, cambiala por una propia.'
              : 'Al cambiarla se cierran tus otras sesiones abiertas.'}
          </p>
          <div className="input-group">
            <PasswordInput className="login-input" autoComplete="current-password"
              placeholder={obligatorio ? 'Contraseña temporal' : 'Contraseña actual'}
              value={actual} onChange={(e) => setActual(e.target.value)} required />
          </div>
          <div className="input-group">
            <PasswordInput className="login-input" autoComplete="new-password" placeholder="Contraseña nueva (mínimo 8)"
              value={nueva} onChange={(e) => setNueva(e.target.value)} required />
          </div>
          <div className="input-group">
            <PasswordInput className="login-input" autoComplete="new-password" placeholder="Repetir contraseña nueva"
              value={repetida} onChange={(e) => setRepetida(e.target.value)} required />
            {error && <div className="password-error">{error}</div>}
            {listo && <div className="mensaje-exito">Contraseña cambiada.</div>}
          </div>
          <button className="login-btn" type="submit" disabled={guardando || listo}>
            {guardando ? 'Guardando...' : 'Guardar'}
          </button>
          <div className="register-link">
            {obligatorio ? (
              <button type="button" className="link-boton" onClick={salir} disabled={guardando}>Cerrar sesión</button>
            ) : (
              <button type="button" className="link-boton" onClick={() => navigate(rutaInicio())} disabled={guardando}>
                Volver
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
}
