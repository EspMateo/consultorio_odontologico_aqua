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

// Cómo se muestra cada tipo dentro del visor; null = el navegador no lo puede mostrar
const IMAGENES_VISIBLES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp', 'image/bmp'];
const tipoVista = (tipo) => {
  if (IMAGENES_VISIBLES.includes(tipo)) return 'imagen';
  if (tipo === 'application/pdf' || tipo === 'text/plain') return 'documento';
  return null;
};

const bajarBlob = async (anexo) => {
  const res = await axios.get(buildApiUrl(`anexos/${anexo.id}/archivo`), { responseType: 'blob' });
  return URL.createObjectURL(new Blob([res.data], { type: anexo.tipoContenido }));
};

// Con muchas imágenes solo las primeras llevan vista previa, para no bajar todas
const MAXIMO_MINIATURAS = 8;

function Miniatura({ anexo }) {
  const [url, setUrl] = useState(null);
  useEffect(() => {
    let cancelado = false;
    let creada = null;
    bajarBlob(anexo)
      .then((u) => {
        creada = u;
        if (cancelado) URL.revokeObjectURL(u);
        else setUrl(u);
      })
      .catch(() => {});
    return () => {
      cancelado = true;
      if (creada) URL.revokeObjectURL(creada);
    };
  }, [anexo]);
  return url
    ? <img className="anexos-miniatura" src={url} alt="" />
    : <span className="anexos-miniatura anexos-miniatura-cargando" />;
}

const mensajeDeError = (err, porDefecto) => {
  const data = err.response?.data;
  if (typeof data === 'string' && data) return data;
  if (data?.error) return data.error;
  return porDefecto;
};

/**
 * Anexos de la historia clínica del paciente: PDF, radiografías, fotos y
 * estudios. Son del paciente (no de una consulta en particular).
 * Con `categoria` muestra y sube solo los archivos de esa sección (ej. las fotos
 * de ortodoncia); `miniaturas` muestra una vista previa de las imágenes.
 */
export default function AnexosHistoria({ paciente, categoria = null, miniaturas = false }) {
  const [anexos, setAnexos] = useState([]);
  const [cargando, setCargando] = useState(false);
  const [subiendo, setSubiendo] = useState(false);
  const [error, setError] = useState('');
  const [archivos, setArchivos] = useState([]);
  const [descripcion, setDescripcion] = useState('');
  const [arrastrando, setArrastrando] = useState(false);
  // Anexo que se está por borrar (abre el modal de confirmación)
  const [aBorrar, setABorrar] = useState(null);
  const [borrando, setBorrando] = useState(false);
  // Anexo abierto en el visor: { anexo, url, error }
  const [visor, setVisor] = useState(null);
  const inputRef = useRef(null);

  const cargar = useCallback(async () => {
    if (!paciente?.id) return;
    setCargando(true);
    setError('');
    try {
      const res = await axios.get(buildApiUrl(`anexos/paciente/${paciente.id}`), {
        params: categoria ? { categoria } : undefined,
      });
      setAnexos(res.data);
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudieron cargar los anexos.'));
    } finally {
      setCargando(false);
    }
  }, [paciente?.id, categoria]);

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
      if (categoria) datos.append('categoria', categoria);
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

  // Abre el visor dentro de la página (modal), no en otra pestaña
  const ver = (anexo) => setVisor({ anexo, url: null, error: '' });

  // Baja el archivo del anexo abierto en el visor y libera el anterior
  const anexoVisor = visor?.anexo;
  useEffect(() => {
    if (!anexoVisor) return undefined;
    let cancelado = false;
    let url = null;
    if (tipoVista(anexoVisor.tipoContenido)) {
      bajarBlob(anexoVisor)
        .then((u) => {
          url = u;
          if (cancelado) URL.revokeObjectURL(u);
          else setVisor((v) => (v?.anexo === anexoVisor ? { ...v, url: u } : v));
        })
        .catch((err) => {
          if (!cancelado) {
            setVisor((v) => (v?.anexo === anexoVisor
              ? { ...v, error: mensajeDeError(err, 'No se pudo abrir el archivo.') } : v));
          }
        });
    }
    return () => {
      cancelado = true;
      if (url) URL.revokeObjectURL(url);
    };
  }, [anexoVisor]);

  const indiceVisor = anexoVisor ? anexos.findIndex((a) => a.id === anexoVisor.id) : -1;
  const moverVisor = (paso) => {
    if (indiceVisor < 0 || anexos.length < 2) return;
    ver(anexos[(indiceVisor + paso + anexos.length) % anexos.length]);
  };

  // Teclado del visor: Escape cierra, flechas pasan de anexo
  useEffect(() => {
    if (!anexoVisor) return undefined;
    const alTeclear = (e) => {
      if (e.key === 'Escape') setVisor(null);
      else if (e.key === 'ArrowRight') moverVisor(1);
      else if (e.key === 'ArrowLeft') moverVisor(-1);
    };
    window.addEventListener('keydown', alTeclear);
    return () => window.removeEventListener('keydown', alTeclear);
  });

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

  const confirmarBorrado = async () => {
    const anexo = aBorrar;
    setBorrando(true);
    setError('');
    try {
      await axios.delete(buildApiUrl(`anexos/${anexo.id}`));
      setAnexos((lista) => lista.filter((a) => a.id !== anexo.id));
      setABorrar(null);
    } catch (err) {
      setABorrar(null);
      setError(mensajeDeError(err, 'No se pudo eliminar el anexo.'));
    } finally {
      setBorrando(false);
    }
  };

  // Escape cierra el modal
  useEffect(() => {
    if (!aBorrar) return undefined;
    const alTeclear = (e) => {
      if (e.key === 'Escape' && !borrando) setABorrar(null);
    };
    window.addEventListener('keydown', alTeclear);
    return () => window.removeEventListener('keydown', alTeclear);
  }, [aBorrar, borrando]);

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
        <p className="anexos-vacio">Todavía no hay archivos.</p>
      ) : (
        <ul className="anexos-lista">
          {anexos.map((a, i) => (
            <li key={a.id} className="anexos-item">
              {miniaturas && i < MAXIMO_MINIATURAS && tipoVista(a.tipoContenido) === 'imagen' ? (
                <button type="button" className="anexos-miniatura-btn" onClick={() => ver(a)} aria-label={`Ver ${a.nombreArchivo}`}>
                  <Miniatura anexo={a} />
                </button>
              ) : (
                <span className={`anexos-icono anexos-icono-${icono(a.tipoContenido).toLowerCase()}`}>
                  {icono(a.tipoContenido)}
                </span>
              )}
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
                <button type="button" className="anexos-btn anexos-btn-eliminar" onClick={() => setABorrar(a)}>
                  Eliminar
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      {visor && (
        <div className="anexos-visor-fondo" onClick={() => setVisor(null)}>
          <div
            className="anexos-visor"
            role="dialog"
            aria-modal="true"
            aria-label={visor.anexo.nombreArchivo}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="anexos-visor-barra">
              <div className="anexos-visor-titulo">
                <strong>{visor.anexo.nombreArchivo}</strong>
                {visor.anexo.descripcion && <span>{visor.anexo.descripcion}</span>}
              </div>
              {anexos.length > 1 && (
                <span className="anexos-visor-contador">{indiceVisor + 1} / {anexos.length}</span>
              )}
              <button type="button" className="anexos-btn" onClick={() => descargar(visor.anexo)}>
                Descargar
              </button>
              <button type="button" className="anexos-btn" onClick={() => setVisor(null)} autoFocus>
                Cerrar
              </button>
            </div>

            <div className="anexos-visor-contenido">
              {anexos.length > 1 && (
                <button
                  type="button"
                  className="anexos-visor-flecha anexos-visor-anterior"
                  onClick={() => moverVisor(-1)}
                  aria-label="Anterior"
                >
                  ‹
                </button>
              )}

              {!tipoVista(visor.anexo.tipoContenido) ? (
                <div className="anexos-visor-aviso">
                  <p>Este tipo de archivo no se puede ver en el navegador.</p>
                  <button type="button" className="anexos-btn-subir" onClick={() => descargar(visor.anexo)}>
                    Descargar
                  </button>
                </div>
              ) : visor.error ? (
                <div className="anexos-visor-aviso"><p>{visor.error}</p></div>
              ) : !visor.url ? (
                <div className="anexos-visor-aviso"><p>Cargando...</p></div>
              ) : tipoVista(visor.anexo.tipoContenido) === 'imagen' ? (
                <img src={visor.url} alt={visor.anexo.descripcion || visor.anexo.nombreArchivo} />
              ) : (
                <iframe src={visor.url} title={visor.anexo.nombreArchivo} />
              )}

              {anexos.length > 1 && (
                <button
                  type="button"
                  className="anexos-visor-flecha anexos-visor-siguiente"
                  onClick={() => moverVisor(1)}
                  aria-label="Siguiente"
                >
                  ›
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      {aBorrar && (
        <div className="anexos-modal-fondo" onClick={() => !borrando && setABorrar(null)}>
          <div
            className="anexos-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="anexos-modal-titulo"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="anexos-modal-icono" aria-hidden="true">!</div>
            <h4 id="anexos-modal-titulo">Eliminar anexo</h4>
            <p>
              ¿Seguro que querés eliminar <strong>{aBorrar.nombreArchivo}</strong>?
            </p>
            {aBorrar.descripcion && <p className="anexos-modal-detalle">{aBorrar.descripcion}</p>}
            <p className="anexos-modal-aviso">Esta acción no se puede deshacer.</p>
            <div className="anexos-modal-botones">
              <button
                type="button"
                className="anexos-btn"
                onClick={() => setABorrar(null)}
                disabled={borrando}
                autoFocus
              >
                Cancelar
              </button>
              <button
                type="button"
                className="anexos-btn-confirmar-borrado"
                onClick={confirmarBorrado}
                disabled={borrando}
              >
                {borrando ? 'Eliminando...' : 'Eliminar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
