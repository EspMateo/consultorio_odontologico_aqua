import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import Loader from '../Loader';
import PasswordInput from '../PasswordInput';
import '../styles/Register.css';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const ESPERA_REENVIO_SEG = 60;

// Mensaje legible a partir de un error de axios
const mensajeDeError = (err, porDefecto) => {
  if (!err.response) {
    return 'Error al conectar con el servidor. Por favor, verifica tu conexión.';
  }
  const data = err.response.data;
  if (typeof data === 'string' && data) return data;
  if (data?.detalles) return Object.values(data.detalles).join('. ');
  return porDefecto;
};

/**
 * Registro en tres pasos:
 * 1. datos  -> se envía un código de 6 dígitos al email
 * 2. codigo -> el usuario ingresa el código para validar el email
 * 3. listo  -> la cuenta queda esperando la aprobación del administrador
 */
function Register() {
  const [paso, setPaso] = useState('datos');
  const [form, setForm] = useState({ name: '', email: '', password: '', confirmar: '' });
  const [codigo, setCodigo] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [aviso, setAviso] = useState('');
  const [cuentaCreada, setCuentaCreada] = useState(false);
  const [esperaReenvio, setEsperaReenvio] = useState(0);

  useEffect(() => {
    if (esperaReenvio <= 0) return undefined;
    const timer = setTimeout(() => setEsperaReenvio((s) => s - 1), 1000);
    return () => clearTimeout(timer);
  }, [esperaReenvio]);

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
    setError('');
  };

  const validarDatos = () => {
    if (!form.name.trim() || !form.email.trim() || !form.password) {
      return 'Por favor, completa todos los campos';
    }
    if (!EMAIL_REGEX.test(form.email.trim())) {
      return 'Formato de email inválido';
    }
    if (form.password.length < 5) {
      return 'La contraseña debe tener al menos 5 caracteres';
    }
    if (form.password !== form.confirmar) {
      return 'Las contraseñas no coinciden';
    }
    return null;
  };

  const handleSolicitar = async (e) => {
    e.preventDefault();
    const invalido = validarDatos();
    if (invalido) {
      setError(invalido);
      return;
    }
    setLoading(true);
    setError('');
    try {
      await axios.post(buildApiUrl('auth/registro'), {
        name: form.name.trim(),
        email: form.email.trim(),
        password: form.password,
      });
      setAviso(`Te enviamos un código de 6 dígitos a ${form.email.trim()}. Revisá también la carpeta de spam.`);
      setEsperaReenvio(ESPERA_REENVIO_SEG);
      setPaso('codigo');
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo iniciar el registro'));
    } finally {
      setLoading(false);
    }
  };

  const handleVerificar = async (e) => {
    e.preventDefault();
    if (!/^\d{6}$/.test(codigo)) {
      setError('El código tiene 6 dígitos');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const res = await axios.post(buildApiUrl('auth/registro/verificar'), {
        email: form.email.trim(),
        codigo,
      });
      setCuentaCreada(res.data?.estado === 'APROBADO');
      setPaso('listo');
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo validar el código'));
    } finally {
      setLoading(false);
    }
  };

  const handleReenviar = async () => {
    setError('');
    setAviso('');
    try {
      await axios.post(buildApiUrl('auth/registro/reenviar'), { email: form.email.trim() });
      setCodigo('');
      setAviso('Te enviamos un código nuevo.');
      setEsperaReenvio(ESPERA_REENVIO_SEG);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo reenviar el código'));
    }
  };

  if (loading) {
    return (
      <div className="register-container">
        <div className="loader-container">
          <Loader mensaje={paso === 'datos' ? 'Enviando código...' : 'Validando código...'} />
        </div>
      </div>
    );
  }

  return (
    <div className="register-container">
      <h2 className="register-title">Registro</h2>

      {paso === 'datos' && (
        <form className="register-form" onSubmit={handleSolicitar}>
          <input className="register-input" name="name" placeholder="Nombre completo" autoComplete="name"
            value={form.name} onChange={handleChange} required />
          <input className="register-input" name="email" type="email" placeholder="Email"
            value={form.email} onChange={handleChange} required />
          <PasswordInput className="register-input" name="password" autoComplete="new-password"
            placeholder="Contraseña (mínimo 5 caracteres)"
            value={form.password} onChange={handleChange} required />
          <PasswordInput className="register-input" name="confirmar" autoComplete="new-password"
            placeholder="Repetir contraseña"
            value={form.confirmar} onChange={handleChange} required />

          {error && <div className="register-msg error">{error}</div>}

          <button className="register-btn" type="submit">Continuar</button>
          <div className="login-link">
            ¿Ya tienes una cuenta? <Link to="/">Inicia sesión aquí</Link>
          </div>
        </form>
      )}

      {paso === 'codigo' && (
        <form className="register-form" onSubmit={handleVerificar}>
          {aviso && <div className="register-msg">{aviso}</div>}
          <input
            className="register-input codigo-input"
            inputMode="numeric"
            autoComplete="one-time-code"
            maxLength={6}
            placeholder="000000"
            value={codigo}
            onChange={(e) => { setCodigo(e.target.value.replace(/\D/g, '')); setError(''); }}
            autoFocus
          />

          {error && <div className="register-msg error">{error}</div>}

          <button className="register-btn" type="submit" disabled={codigo.length !== 6}>
            Validar email
          </button>
          <div className="register-acciones">
            <button type="button" className="register-link-btn" onClick={handleReenviar}
              disabled={esperaReenvio > 0}>
              {esperaReenvio > 0 ? `Reenviar código (${esperaReenvio}s)` : 'Reenviar código'}
            </button>
            <button type="button" className="register-link-btn"
              onClick={() => { setPaso('datos'); setCodigo(''); setError(''); setAviso(''); }}>
              Cambiar datos
            </button>
          </div>
        </form>
      )}

      {paso === 'listo' && (
        <div className="register-form">
          <div className="register-msg exito">
            {cuentaCreada
              ? 'Email validado. Tu cuenta de administrador ya está creada.'
              : 'Email validado. Tu cuenta quedó esperando la aprobación del administrador; '
                + 'te avisaremos por mail cuando esté lista.'}
          </div>
          <Link to="/" className="register-btn register-btn-link">Ir a iniciar sesión</Link>
        </div>
      )}
    </div>
  );
}

export default Register;
