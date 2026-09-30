import axios from 'axios';

// Detectar si estamos ejecutando en Electron
const isElectron = typeof window !== 'undefined' &&
  (window.process?.type === 'renderer' || window.navigator?.userAgent?.includes('Electron'));

// Configuración de la API
// En Electron, puedes usar una URL diferente si es necesario
// Por defecto, usa la variable de entorno o localhost
const getApiBaseUrl = () => {
  // Prioridad: variable de entorno > fallback a localhost
  if (import.meta.env.VITE_API_URL) {
    return import.meta.env.VITE_API_URL;
  }
  // En Electron, asumimos que el backend está en localhost
  // Puedes cambiar esto según tu configuración
  return 'http://localhost:8080/api';
};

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
};

export const borrarSesionLocal = () => {
  ['token', 'refreshToken', 'userId', 'userEmail', 'userName', 'userRol']
    .forEach((clave) => localStorage.removeItem(clave));
};

export const esAdmin = () => localStorage.getItem('userRol') === 'ADMIN';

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
    return Promise.reject(error);
  }
);

// Exportar información útil para debugging
export const isElectronApp = isElectron;
