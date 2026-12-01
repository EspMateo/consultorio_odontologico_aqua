// Utilidades compartidas por las pantallas del administrador

export const formatearFecha = (iso, conHora = false) => {
  if (!iso) return '—';
  const fecha = new Date(iso.length === 10 ? `${iso}T00:00:00` : iso);
  if (Number.isNaN(fecha.getTime())) return iso;
  return conHora || iso.length > 10
    ? fecha.toLocaleString('es-UY', { dateStyle: 'short', timeStyle: 'short' })
    : fecha.toLocaleDateString('es-UY');
};

export const mensajeDeError = (err, porDefecto) => {
  const data = err?.response?.data;
  if (typeof data === 'string' && data) return data;
  if (data?.error) return data.error;
  return porDefecto;
};

export const textoValor = (valor) => {
  if (valor === null || valor === undefined || valor === '') return '—';
  if (typeof valor === 'boolean') return valor ? 'Sí' : 'No';
  if (typeof valor === 'object') return JSON.stringify(valor);
  return String(valor);
};
