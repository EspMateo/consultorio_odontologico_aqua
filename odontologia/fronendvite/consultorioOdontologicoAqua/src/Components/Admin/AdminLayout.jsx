import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl, borrarSesionLocal } from '../../config';
import './Admin.css';

/**
 * Layout del administrador de la aplicación: gestión de cuentas y supervisión
 * de solo lectura. No usa el diseño del dashboard de usuario.
 */
export default function AdminLayout() {
  const navigate = useNavigate();
  const [saliendo, setSaliendo] = useState(false);
  const email = localStorage.getItem('userEmail') || '';

  const cerrarSesion = async () => {
    setSaliendo(true);
    try {
      await axios.post(buildApiUrl('auth/logout'), { refreshToken: localStorage.getItem('refreshToken') });
    } catch {
      // aunque falle, la sesión local se cierra igual
    }
    borrarSesionLocal();
    navigate('/', { replace: true });
  };

  return (
    <div className="admin">
      <header className="admin-header">
        <div className="admin-marca">
          <strong>AQUA</strong>
          <span>Administración</span>
        </div>
        <nav className="admin-nav" aria-label="Secciones de administración">
          <NavLink to="/admin/usuarios" className={({ isActive }) => (isActive ? 'activo' : '')}>Usuarios</NavLink>
          <NavLink to="/admin/supervision" className={({ isActive }) => (isActive ? 'activo' : '')}>Supervisión</NavLink>
        </nav>
        <div className="admin-sesion">
          <span className="admin-email" title={email}>{email}</span>
          <button type="button" className="admin-btn" onClick={() => navigate('/cambiar-password')}>
            Cambiar contraseña
          </button>
          <button type="button" className="admin-btn" onClick={cerrarSesion} disabled={saliendo}>
            {saliendo ? 'Saliendo...' : 'Cerrar sesión'}
          </button>
        </div>
      </header>
      <main className="admin-main">
        <Outlet />
      </main>
    </div>
  );
}
