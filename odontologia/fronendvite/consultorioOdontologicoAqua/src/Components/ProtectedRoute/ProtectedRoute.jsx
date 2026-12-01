import React from 'react';
import { Navigate } from 'react-router-dom';
import { debeCambiarPassword, rutaInicio } from '../../config';

/**
 * Protege una ruta por sesión y por rol. Solo adapta la vista: la autorización
 * real la valida el backend en cada request.
 *
 * - roles: roles permitidos (ej. ['ADMIN'] o ['USER']). Sin roles, alcanza con tener sesión.
 * - permitirCambioPassword: la ruta de cambio de contraseña obligatorio.
 * Si el rol no corresponde, se redirige a la vista de su rol.
 */
const ProtectedRoute = ({ children, roles, permitirCambioPassword = false }) => {
  const token = localStorage.getItem('token');
  if (!token) {
    return <Navigate to="/" replace />;
  }

  if (debeCambiarPassword() && !permitirCambioPassword) {
    return <Navigate to="/cambiar-password" replace />;
  }

  const rol = localStorage.getItem('userRol') || 'USER';
  if (roles && !roles.includes(rol)) {
    return <Navigate to={rutaInicio()} replace />;
  }

  return children;
};

export default ProtectedRoute;
