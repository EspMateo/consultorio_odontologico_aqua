import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import PasswordInput from '../PasswordInput';
import '../styles/Login.css';

const mensajeDeError = (err, porDefecto) =>
  typeof err.response?.data === 'string' && err.response.data ? err.response.data : porDefecto;

/**
 * "¿Olvidaste tu contraseña?": 1) se pide un código al mail, 2) con el código
 * se elige una contraseña nueva. No hace falta que intervenga un admin.
 */
export default function RecuperarPassword() {
  const navigate = useNavigate();
  const [paso, setPaso] = useState(1);
  const [email, setEmail] = useState('');
  const [codigo, setCodigo] = useState('');
  const [nueva, setNueva] = useState('');
  const [repetida, setRepetida] = useState('');
  const [error, setError] = useState('');
  const [aviso, setAviso] = useState('');
  const [enviando, setEnviando] = useState(false);

  const pedirCodigo = async (e) => {
    e?.preventDefault();
    setError('');
    setEnviando(true);
    try {
      const res = await axios.post(buildApiUrl('auth/recuperar'), { email: email.trim() });
      setAviso(res.data.mensaje);
      setPaso(2);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo enviar el código.'));
    } finally {
      setEnviando(false);
    }
  };

  const confirmar = async (e) => {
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
    setEnviando(true);
    try {
      const res = await axios.post(buildApiUrl('auth/recuperar/confirmar'), { email: email.trim(), codigo, nueva });
      setAviso(res.data.mensaje);
      setPaso(3);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo cambiar la contraseña.'));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-container">
        {paso === 1 && (
          <form className="login-form" onSubmit={pedirCodigo}>
            <h2>Recuperar contraseña</h2>
            <p>Escribí el email de tu cuenta y te mandamos un código de 6 dígitos.</p>
            <div className="input-group">
              <input className="login-input" type="email" placeholder="Correo electrónico" autoComplete="email"
                value={email} onChange={(e) => setEmail(e.target.value)} required />
              {error && <div className="password-error">{error}</div>}
            </div>
            <button className="login-btn" type="submit" disabled={enviando}>
              {enviando ? 'Enviando...' : 'Enviar código'}
            </button>
            <div className="register-link"><Link to="/">Volver al inicio de sesión</Link></div>
          </form>
        )}

        {paso === 2 && (
          <form className="login-form" onSubmit={confirmar}>
            <h2>Elegí una contraseña nueva</h2>
            <p>{aviso} Vence en 15 minutos.</p>
            <div className="input-group">
              <input className="login-input" inputMode="numeric" maxLength={6} placeholder="Código de 6 dígitos"
                autoComplete="one-time-code" value={codigo}
                onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ''))} required />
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
            <button className="login-btn" type="submit" disabled={enviando}>
              {enviando ? 'Guardando...' : 'Guardar contraseña'}
            </button>
            <div className="register-link">
              ¿No te llegó? <button type="button" className="link-boton" onClick={pedirCodigo} disabled={enviando}>
                Reenviar código
              </button>
            </div>
          </form>
        )}

        {paso === 3 && (
          <div className="login-form">
            <h2>Contraseña actualizada</h2>
            <p>{aviso}</p>
            <button className="login-btn" type="button" onClick={() => navigate('/', { replace: true })}>
              Iniciar sesión
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
