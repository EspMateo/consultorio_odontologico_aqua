import axios from 'axios';
import { reiniciarVistasCargadas } from './Components/Skeleton/vistasCargadas';

// URL de la API: VITE_API_URL (Vercel / .env) o el backend local en desarrollo
const getApiBaseUrl = () => import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

export const API_BASE_URL = getApiBaseUrl();

// Función helper para construir URLs completas
export const buildApiUrl = (endpoint) => {
  return `${API_BASE_URL}${endpoint.startsWith('/') ? endpoint : `/${endpoint}`}`;
};

// Sesión: el JWT dura 30 minutos y se renueva solo con el refresh token
export const guardarSesion = (data) => {
  localStorage.setItem('token', data.token);
  localStorage.setItem('refreshToken', data.refreshToken);
  localStorage.setItem('userId', data.id);
  localStorage.setItem('userEmail', data.email);
  localStorage.setItem('userName', data.name || '');
  localStorage.setItem('userRol', data.rol || 'USER');
  localStorage.setItem('debeCambiarPassword', data.debeCambiarPassword ? 'true' : 'false');
};

export const borrarSesionLocal = () => {
  reiniciarVistasCargadas();
  ['token', 'refreshToken', 'userId', 'userEmail', 'userName', 'userRol', 'debeCambiarPassword']
    .forEach((clave) => localStorage.removeItem(clave));
};

export const esAdmin = () => localStorage.getItem('userRol') === 'ADMIN';

export const debeCambiarPassword = () => localStorage.getItem('debeCambiarPassword') === 'true';

// Vista de inicio según el rol: ADMIN administra la app, USER usa el consultorio
export const rutaInicio = () => {
  if (!localStorage.getItem('token')) return '/';
  if (debeCambiarPassword()) return '/cambiar-password';
  return esAdmin() ? '/admin' : '/dashboard';
};

// Adjuntar automáticamente el token JWT (guardado en el login) a cada request
axios.interceptors.request.use((requestConfig) => {
  const token = localStorage.getItem('token');
  if (token) {
    requestConfig.headers.Authorization = `Bearer ${token}`;
  }
  return requestConfig;
});

// Si varios requests reciben 401 a la vez, comparten una sola renovación
let renovacionEnCurso = null;

const renovarToken = () => {
  if (!renovacionEnCurso) {
    const refreshToken = localStorage.getItem('refreshToken');
    renovacionEnCurso = axios.post(buildApiUrl('auth/refresh'), { refreshToken })
      .then((res) => {
        guardarSesion(res.data);
        return res.data.token;
      })
      .finally(() => {
        renovacionEnCurso = null;
      });
  }
  return renovacionEnCurso;
};

// Si el backend responde 401 (token vencido o inválido), intentar renovar la
// sesión una vez y repetir el request; si no se puede, volver al login.
axios.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error.config;
    const esEndpointAuth = original?.url?.includes('/auth/');

    if (error.response?.status === 401 && original && !esEndpointAuth) {
      if (!original._reintentado && localStorage.getItem('refreshToken')) {
        original._reintentado = true;
        try {
          const token = await renovarToken();
          original.headers.Authorization = `Bearer ${token}`;
          return axios(original);
        } catch {
          // el refresh token también venció: cae al cierre de sesión
        }
      }
      borrarSesionLocal();
      window.location.hash = '#/';
    }
    // Contraseña temporal: el backend no deja usar nada más hasta cambiarla
    if (error.response?.status === 403 && error.response?.data?.debeCambiarPassword) {
      localStorage.setItem('debeCambiarPassword', 'true');
      window.location.hash = '#/cambiar-password';
    }
    return Promise.reject(error);
  }
);
