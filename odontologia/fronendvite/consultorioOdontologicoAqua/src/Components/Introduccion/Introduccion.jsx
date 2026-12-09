import React, { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import './Introduccion.css';

/*
 * Botón "Introducción": recorre la pantalla paso a paso resaltando cada parte,
 * como el del odontograma. Cada paso es { selector, titulo, texto }; sin
 * selector la tarjeta aparece centrada. Los pasos cuyo elemento no está en
 * pantalla (por ejemplo, una tabla vacía) se saltean.
 */

const ANCHO_TARJETA = 320;
const MARGEN = 8;
const SEPARACION = 12;

const esVisible = (el) => Boolean(el) && el.getClientRects().length > 0;

export default function BotonIntroduccion({ pasos }) {
  const [activos, setActivos] = useState(null);

  const iniciar = () => {
    const visibles = pasos.filter((p) => !p.selector || esVisible(document.querySelector(p.selector)));
    if (visibles.length > 0) setActivos(visibles);
  };

  return (
    <>
      <button type="button" className="intro-boton" onClick={iniciar} title="Introducción" aria-label="Introducción">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
          strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <circle cx="12" cy="12" r="10" />
          <path d="M12 16v-4M12 8h.01" />
        </svg>
      </button>
      {activos && createPortal(<Recorrido pasos={activos} onCerrar={() => setActivos(null)} />, document.body)}
    </>
  );
}

function Recorrido({ pasos, onCerrar }) {
  const [indice, setIndice] = useState(0);
  const [rect, setRect] = useState(null);
  const [posicion, setPosicion] = useState(null);
  const tarjetaRef = useRef(null);
  const siguienteRef = useRef(null);

  const paso = pasos[indice];
  const esUltimo = indice === pasos.length - 1;

  const ir = useCallback((nuevo) => setIndice(Math.max(0, Math.min(pasos.length - 1, nuevo))), [pasos.length]);
  const avanzar = useCallback(() => (esUltimo ? onCerrar() : ir(indice + 1)), [esUltimo, onCerrar, ir, indice]);

  // Medir el elemento del paso (y volver a medir si cambia el tamaño o hay scroll)
  useLayoutEffect(() => {
    const el = paso.selector ? document.querySelector(paso.selector) : null;
    if (!esVisible(el)) {
      setRect(null);
      return undefined;
    }
    el.scrollIntoView({ block: 'center', inline: 'nearest' });
    const medir = () => setRect(el.getBoundingClientRect());
    medir();
    window.addEventListener('resize', medir);
    window.addEventListener('scroll', medir, true);
    return () => {
      window.removeEventListener('resize', medir);
      window.removeEventListener('scroll', medir, true);
    };
  }, [paso]);

  // Ubicar la tarjeta debajo del elemento, o arriba si no entra
  useLayoutEffect(() => {
    if (!rect || !tarjetaRef.current) {
      setPosicion(null);
      return;
    }
    const alto = tarjetaRef.current.offsetHeight;
    const ancho = Math.min(ANCHO_TARJETA, window.innerWidth - 2 * MARGEN);
    let top = rect.bottom + SEPARACION;
    if (top + alto > window.innerHeight - MARGEN && rect.top - SEPARACION - alto >= MARGEN) {
      top = rect.top - SEPARACION - alto;
    }
    top = Math.max(MARGEN, Math.min(top, window.innerHeight - alto - MARGEN));
    const left = Math.max(MARGEN, Math.min(rect.left, window.innerWidth - ancho - MARGEN));
    setPosicion({ top, left });
  }, [rect, indice]);

  useEffect(() => {
    siguienteRef.current?.focus();
  }, [indice]);

  useEffect(() => {
    const teclado = (e) => {
      if (e.key === 'Escape') onCerrar();
      else if (e.key === 'ArrowRight') avanzar();
      else if (e.key === 'ArrowLeft') ir(indice - 1);
    };
    document.addEventListener('keydown', teclado);
    return () => document.removeEventListener('keydown', teclado);
  }, [avanzar, ir, indice, onCerrar]);

  return (
    <div className="intro-capa">
      {rect ? (
        <div
          className="intro-resaltado"
          style={{ top: rect.top - 6, left: rect.left - 6, width: rect.width + 12, height: rect.height + 12 }}
        />
      ) : (
        <div className="intro-fondo" />
      )}
      <div
        ref={tarjetaRef}
        className={`intro-tarjeta${rect ? '' : ' intro-tarjeta-centro'}`}
        style={rect && posicion ? posicion : undefined}
        role="dialog"
        aria-labelledby="intro-titulo"
      >
        <div className="intro-contador">{indice + 1} / {pasos.length}</div>
        <div className="intro-titulo" id="intro-titulo">{paso.titulo}</div>
        <div className="intro-texto">{paso.texto}</div>
        <div className="intro-acciones">
          <button type="button" className="intro-btn intro-omitir" onClick={onCerrar}>Omitir</button>
          <button type="button" className="intro-btn" onClick={() => ir(indice - 1)} disabled={indice === 0}>Atrás</button>
          <button type="button" className="intro-btn intro-siguiente" ref={siguienteRef} onClick={avanzar}>
            {esUltimo ? 'Listo' : 'Siguiente'}
          </button>
        </div>
      </div>
    </div>
  );
}
