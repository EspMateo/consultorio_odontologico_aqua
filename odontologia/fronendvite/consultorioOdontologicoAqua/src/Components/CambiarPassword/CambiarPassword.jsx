import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl, guardarSesion, borrarSesionLocal, rutaInicio } from '../../config';
import PasswordInput from '../PasswordInput';
import '../styles/Login.css';

/**
 * Cambio de contraseña obligatorio después de un alta manual o de un reseteo
 * hecho por el administrador (contraseña temporal recibida por mail).
 */
export default function CambiarPassword() {
  const navigate = useNavigate();
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const [repetida, setRepetida] = useState('');
  const [error, setError] = useState('');
  const [guardando, setGuardando] = useState(false);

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
      navigate(rutaInicio(), { replace: true });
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
          <h2>Elegí una contraseña nueva</h2>
          <p>Estás usando una contraseña temporal. Para continuar, cambiala por una propia.</p>
          <div className="input-group">
            <PasswordInput className="login-input" autoComplete="current-password" placeholder="Contraseña temporal"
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
          </div>
          <button className="login-btn" type="submit" disabled={guardando}>
            {guardando ? 'Guardando...' : 'Guardar'}
          </button>
          <div className="register-link">
            <button type="button" className="link-boton" onClick={salir} disabled={guardando}>Cerrar sesión</button>
          </div>
        </form>
      </div>
    </div>
  );
}
