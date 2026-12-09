import React, { useEffect, useState } from 'react';
import { vistaCargada, marcarVistaCargada } from './vistasCargadas';
import './Skeleton.css';

const DEMORA_MIN_MS = 800;
const DEMORA_MAX_MS = 1200;

/**
 * La primera vez que se entra a una vista en la sesión muestra su skeleton
 * entre 0,8 y 1,2 s. Mientras tanto la vista real ya está montada (oculta), así
 * sus datos se piden en paralelo y al terminar aparece sin volver a montarse.
 * Las visitas siguientes son instantáneas; si una vista todavía está pidiendo
 * datos, muestra su propio estado de carga.
 *
 * Usarlo con key={vista} para que cada vista tenga su propio estado.
 */
export default function CargaConSkeleton({ vista, skeleton, children }) {
  const [mostrar, setMostrar] = useState(() => Boolean(vista && skeleton) && !vistaCargada(vista));

  useEffect(() => {
    if (!mostrar) return undefined;
    const demora = DEMORA_MIN_MS + Math.random() * (DEMORA_MAX_MS - DEMORA_MIN_MS);
    const timer = setTimeout(() => {
      marcarVistaCargada(vista);
      setMostrar(false);
    }, demora);
    return () => clearTimeout(timer);
  }, [mostrar, vista]);

  // El árbol es siempre el mismo para que la vista real no se vuelva a montar;
  // ya cargada, los contenedores usan display: contents y no afectan el diseño.
  return (
    <div className={mostrar ? 'carga-skeleton' : 'carga-skeleton-lista'}>
      {mostrar && (
        <div className="carga-skeleton-placeholder" role="status" aria-busy="true" aria-label="Cargando">
          {skeleton}
        </div>
      )}
      <div className={mostrar ? 'carga-skeleton-real' : 'carga-skeleton-lista'} aria-hidden={mostrar || undefined}>
        {children}
      </div>
    </div>
  );
}
