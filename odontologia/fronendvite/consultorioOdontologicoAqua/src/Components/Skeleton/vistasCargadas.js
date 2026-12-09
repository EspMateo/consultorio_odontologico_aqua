// Vistas que ya se mostraron en esta sesión. Se guardan en sessionStorage para que
// recargar la página no vuelva a mostrar el skeleton; se borran al iniciar o
// cerrar sesión, así cada ingreso arranca con la carga inicial.
const CLAVE = 'aqua.vistasCargadas';

const leer = () => {
  try {
    return new Set(JSON.parse(sessionStorage.getItem(CLAVE)) || []);
  } catch {
    return new Set();
  }
};

export const vistaCargada = (vista) => leer().has(vista);

export const marcarVistaCargada = (vista) => {
  const vistas = leer();
  vistas.add(vista);
  sessionStorage.setItem(CLAVE, JSON.stringify([...vistas]));
};

export const reiniciarVistasCargadas = () => sessionStorage.removeItem(CLAVE);
