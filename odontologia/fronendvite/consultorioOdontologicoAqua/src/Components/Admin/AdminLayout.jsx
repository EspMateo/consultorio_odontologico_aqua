import React, { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl, borrarSesionLocal } from '../../config';
import './Admin.css';
import CargaConSkeleton from '../Skeleton/CargaConSkeleton';
import { SkeletonAdminUsuarios, SkeletonAdminSupervision, SkeletonPerfil } from '../Skeleton/SkeletonsVistas';

// Secciones que muestran su skeleton la primera vez que se abren en la sesión
const VISTAS = {
  '/admin/usuarios': { vista: 'admin-usuarios', skeleton: <SkeletonAdminUsuarios /> },
  '/admin/supervision': { vista: 'admin-supervision', skeleton: <SkeletonAdminSupervision /> },
  '/admin/perfil': { vista: 'admin-perfil', skeleton: <SkeletonPerfil /> },
};

/**
 * Layout del administrador de la aplicación: gestión de cuentas y supervisión
 * de solo lectura. No usa el diseño del dashboard de usuario.
 */
export default function AdminLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const vistaActual = VISTAS[location.pathname.replace(/\/+$/, '')];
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
          <NavLink to="/admin/perfil" className={({ isActive }) => `admin-email${isActive ? ' activo' : ''}`} title="Mi perfil">
            {email}
          </NavLink>
          <button type="button" className="admin-btn" onClick={cerrarSesion} disabled={saliendo}>
            {saliendo ? 'Saliendo...' : 'Cerrar sesión'}
          </button>
        </div>
      </header>
      <main className="admin-main">
        <CargaConSkeleton key={location.pathname} vista={vistaActual?.vista} skeleton={vistaActual?.skeleton}>
          <Outlet />
        </CargaConSkeleton>
      </main>
    </div>
  );
}
