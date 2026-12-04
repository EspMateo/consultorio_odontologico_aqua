import React, { useCallback, useEffect, useRef, useState } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import './AnexosHistoria.css';

const TAMANIO_MAXIMO = 20 * 1024 * 1024;
const ACEPTADOS = '.pdf,.jpg,.jpeg,.png,.gif,.webp,.bmp,.tif,.tiff,.heic,.dcm,.doc,.docx,.txt';

const formatearTamanio = (bytes) => {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
};

const formatearFechaHora = (valor) => {
  const [fecha, hora = ''] = String(valor).split('T');
  const [a, m, d] = fecha.split('-');
  return `${d}/${m}/${a} ${hora.slice(0, 5)}`;
};

const icono = (tipo) => {
  if (tipo === 'application/pdf') return 'PDF';
  if (tipo.startsWith('image/')) return 'IMG';
  if (tipo === 'application/dicom') return 'DCM';
  if (tipo.includes('word')) return 'DOC';
  return 'TXT';
};

const mensajeDeError = (err, porDefecto) => {
  const data = err.response?.data;
  if (typeof data === 'string' && data) return data;
  if (data?.error) return data.error;
  return porDefecto;
};

/**
 * Anexos de la historia clínica del paciente: PDF, radiografías, fotos y
 * estudios. Son del paciente (no de una consulta en particular).
 */
export default function AnexosHistoria({ paciente }) {
  const [anexos, setAnexos] = useState([]);
  const [cargando, setCargando] = useState(false);
  const [subiendo, setSubiendo] = useState(false);
  const [error, setError] = useState('');
  const [archivos, setArchivos] = useState([]);
  const [descripcion, setDescripcion] = useState('');
  const [arrastrando, setArrastrando] = useState(false);
  const inputRef = useRef(null);

  const cargar = useCallback(async () => {
    if (!paciente?.id) return;
    setCargando(true);
    setError('');
    try {
      const res = await axios.get(buildApiUrl(`anexos/paciente/${paciente.id}`));
      setAnexos(res.data);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudieron cargar los anexos.'));
    } finally {
      setCargando(false);
    }
  }, [paciente?.id]);

  useEffect(() => {
    setAnexos([]);
    setArchivos([]);
    setDescripcion('');
    cargar();
  }, [cargar]);

  const elegir = (lista) => {
    const nuevos = Array.from(lista || []);
    const grandes = nuevos.filter((f) => f.size > TAMANIO_MAXIMO);
    setError(grandes.length ? `Superan los 20 MB: ${grandes.map((f) => f.name).join(', ')}` : '');
    setArchivos(nuevos.filter((f) => f.size <= TAMANIO_MAXIMO));
  };

  const subir = async () => {
    if (!archivos.length) return;
    setSubiendo(true);
    setError('');
    const fallidos = [];
    for (const archivo of archivos) {
      const datos = new FormData();
      datos.append('archivo', archivo);
      if (descripcion.trim()) datos.append('descripcion', descripcion.trim());
      try {
        await axios.post(buildApiUrl(`anexos/paciente/${paciente.id}`), datos);
      } catch (err) {
        fallidos.push(`${archivo.name}: ${mensajeDeError(err, 'error al subir')}`);
      }
    }
    setSubiendo(false);
    setArchivos([]);
    setDescripcion('');
    if (inputRef.current) inputRef.current.value = '';
    if (fallidos.length) setError(fallidos.join(' · '));
    cargar();
  };

  const bajarBlob = async (anexo) => {
    const res = await axios.get(buildApiUrl(`anexos/${anexo.id}/archivo`), { responseType: 'blob' });
    return URL.createObjectURL(new Blob([res.data], { type: anexo.tipoContenido }));
  };

  // Abre en otra pestaña (PDF e imágenes se ven en el navegador)
  const ver = async (anexo) => {
    const ventana = window.open('', '_blank');
    try {
      const url = await bajarBlob(anexo);
      if (ventana) ventana.location.href = url;
      else window.location.href = url;
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (err) {
      ventana?.close();
      setError(mensajeDeError(err, 'No se pudo abrir el archivo.'));
    }
  };

  const descargar = async (anexo) => {
    try {
      const url = await bajarBlob(anexo);
      const a = document.createElement('a');
      a.href = url;
      a.download = anexo.nombreArchivo;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 10000);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo descargar el archivo.'));
    }
  };

  const eliminar = async (anexo) => {
    if (!window.confirm(`¿Eliminar el anexo "${anexo.nombreArchivo}"?`)) return;
    setError('');
    try {
      await axios.delete(buildApiUrl(`anexos/${anexo.id}`));
      setAnexos((lista) => lista.filter((a) => a.id !== anexo.id));
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo eliminar el anexo.'));
    }
  };

  if (!paciente) {
    return <p className="anexos-vacio">Elegí un paciente para ver sus anexos.</p>;
  }

  return (
    <div className="anexos">
      {error && <div className="anexos-error">{error}</div>}

      <div
        className={`anexos-zona${arrastrando ? ' anexos-zona-activa' : ''}`}
        onDragOver={(e) => { e.preventDefault(); setArrastrando(true); }}
        onDragLeave={() => setArrastrando(false)}
        onDrop={(e) => { e.preventDefault(); setArrastrando(false); elegir(e.dataTransfer.files); }}
        onClick={() => inputRef.current?.click()}
        role="button"
        tabIndex={0}
        onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') inputRef.current?.click(); }}
      >
        <input
          ref={inputRef}
          type="file"
          multiple
          accept={ACEPTADOS}
          hidden
          onChange={(e) => elegir(e.target.files)}
        />
        {archivos.length ? (
          <span>{archivos.map((f) => `${f.name} (${formatearTamanio(f.size)})`).join(', ')}</span>
        ) : (
          <span>
            Arrastrá archivos acá o <strong>hacé click para elegir</strong>
            <small>PDF, radiografías e imágenes, DICOM, Word o TXT · hasta 20 MB cada uno</small>
          </span>
        )}
      </div>

      {archivos.length > 0 && (
        <div className="anexos-subir">
          <input
            type="text"
            value={descripcion}
            onChange={(e) => setDescripcion(e.target.value)}
            placeholder="Descripción (opcional): ej. Radiografía panorámica"
            maxLength={500}
          />
          <button type="button" className="anexos-btn-subir" onClick={subir} disabled={subiendo}>
            {subiendo ? 'Subiendo...' : `Subir ${archivos.length > 1 ? `${archivos.length} archivos` : 'archivo'}`}
          </button>
          <button
            type="button"
            className="anexos-btn"
            onClick={() => { setArchivos([]); if (inputRef.current) inputRef.current.value = ''; }}
            disabled={subiendo}
          >
            Cancelar
          </button>
        </div>
      )}

      {cargando ? (
        <p className="anexos-vacio">Cargando anexos...</p>
      ) : anexos.length === 0 ? (
        <p className="anexos-vacio">Este paciente todavía no tiene anexos.</p>
      ) : (
        <ul className="anexos-lista">
          {anexos.map((a) => (
            <li key={a.id} className="anexos-item">
              <span className={`anexos-icono anexos-icono-${icono(a.tipoContenido).toLowerCase()}`}>
                {icono(a.tipoContenido)}
              </span>
              <div className="anexos-datos">
                <button type="button" className="anexos-nombre" onClick={() => ver(a)} title="Ver">
                  {a.nombreArchivo}
                </button>
                {a.descripcion && <span className="anexos-descripcion">{a.descripcion}</span>}
                <small>
                  {formatearFechaHora(a.fechaSubida)} · {formatearTamanio(a.tamanioBytes)}
                  {a.subidoPor ? ` · ${a.subidoPor}` : ''}
                </small>
              </div>
              <div className="anexos-acciones">
                <button type="button" className="anexos-btn" onClick={() => ver(a)}>Ver</button>
                <button type="button" className="anexos-btn" onClick={() => descargar(a)}>Descargar</button>
                <button type="button" className="anexos-btn anexos-btn-eliminar" onClick={() => eliminar(a)}>
                  Eliminar
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
