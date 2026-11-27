import { useEffect, useState } from 'react';

// true cuando la pantalla es de celular (mismo corte que los @media de los CSS)
const CONSULTA = '(max-width: 768px)';

export default function useEsMovil() {
  const [esMovil, setEsMovil] = useState(() => window.matchMedia(CONSULTA).matches);

  useEffect(() => {
    const mq = window.matchMedia(CONSULTA);
    const actualizar = (e) => setEsMovil(e.matches);
    mq.addEventListener('change', actualizar);
    return () => mq.removeEventListener('change', actualizar);
  }, []);

  return esMovil;
}
