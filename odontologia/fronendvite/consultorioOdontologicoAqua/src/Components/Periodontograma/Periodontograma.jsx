import React, { useState, useEffect, useRef } from 'react';
import { useParams, useLocation } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import { OdontogramShell, PerioChart, getStatusChart, importStatus } from 'react-advanced-odontogram';
import 'react-advanced-odontogram/style.css';
import './Periodontograma.css';

const AQUA_THEME = {
  colors: {
    accent: '#06b6d4',
    accent2: '#0891b2',
  },
};

const Periodontograma = () => {
  const { id } = useParams();
  const location = useLocation();

  const [paciente, setPaciente] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState(null);
  const [observaciones, setObservaciones] = useState('');

  // El motor de react-advanced-odontogram vive fuera de React (singleton a
  // nivel de módulo, compartido con la pestaña Odontograma); guardamos el
  // payload cargado y lo hidratamos recién cuando PerioChart ya está montado.
  const initialStatusRef = useRef(null);
  const hydratedRef = useRef(false);
  const shellRef = useRef(null);

  useEffect(() => {
    hydratedRef.current = false;

    const fetchPacienteData = async () => {
      try {
        let pacienteData;
        if (location.state?.paciente) {
          pacienteData = location.state.paciente;
        } else {
          const response = await axios.get(buildApiUrl(`pacientes/${id}`));
          pacienteData = response.data;
        }

        setPaciente({
          id: pacienteData.id,
          nombre: `${pacienteData.name} ${pacienteData.lastname}`,
        });

        await cargarPeriodontogramaMasReciente(pacienteData.id);
      } catch (error) {
        setMessage('Error al cargar los datos del paciente');
      } finally {
        setLoading(false);
      }
    };

    fetchPacienteData();
  }, [id, location.state]);

  // El odontograma es la fuente de verdad de qué dientes están presentes
  // (campo `toothSelection` de cada diente: "none" = ausente, "implant",
  // "milktooth", etc). El periodontograma guarda su propio snapshot del
  // chart completo (incluye `toothSelection` porque comparten la misma
  // estructura), pero ese snapshot queda congelado al momento de guardar:
  // si más tarde se extrae un diente en el odontograma, el periodontograma
  // guardado no se entera solo. Por eso, en cada carga, pisamos el
  // `toothSelection` de cada diente con el valor MÁS RECIENTE del
  // odontograma, preservando el resto de los datos del periodontograma
  // (en particular `perio`, donde vive el sondaje/margen/sangrado/etc).
  const fusionarPresenciaDesdeOdontograma = (chartPeriodontograma, chartOdontograma) => {
    if (!chartOdontograma?.teeth) return chartPeriodontograma;

    const base = chartPeriodontograma
      ? JSON.parse(JSON.stringify(chartPeriodontograma))
      : { version: chartOdontograma.version, globals: chartOdontograma.globals, teeth: {} };

    if (!base.teeth) base.teeth = {};

    Object.entries(chartOdontograma.teeth).forEach(([numero, dienteOdontograma]) => {
      if (base.teeth[numero]) {
        base.teeth[numero] = {
          ...base.teeth[numero],
          toothSelection: dienteOdontograma.toothSelection,
        };
      } else {
        base.teeth[numero] = { ...dienteOdontograma };
      }
    });

    return base;
  };

  const cargarPeriodontogramaMasReciente = async (pacienteId) => {
    let chartOdontograma = null;
    try {
      const odontoResponse = await axios.get(buildApiUrl(`odontogramas/paciente/${pacienteId}/reciente`));
      chartOdontograma = odontoResponse.data?.datosDientes || null;
    } catch (error) {
      chartOdontograma = null;
    }

    let chartPeriodontograma = null;
    try {
      const response = await axios.get(buildApiUrl(`periodontograma/paciente/${pacienteId}/reciente`));
      setObservaciones(response.data?.observaciones || '');
      chartPeriodontograma = response.data?.datosPeriodontograma || null;
    } catch (error) {
      setObservaciones('');
      chartPeriodontograma = null;
    }

    initialStatusRef.current = fusionarPresenciaDesdeOdontograma(chartPeriodontograma, chartOdontograma);
  };

  // PerioChart no bloquea la edición de un diente marcado ausente en el
  // odontograma (solo cambia el dibujo del diente) — así que lo hacemos a
  // mano: cada fila de la grilla ("Vestibular PD", "Furcación", etc.) es un
  // hijo más de `.perio-fullgrid-arch`, alineado por posición horizontal
  // (grid-column implícito) con la celda de encabezado del diente
  // (`[data-perio-tooth-header]`). Ubicamos esa columna por posición (no hay
  // atributo de diente en las celdas de datos) y la des-habilitamos.
  // Es una integración con el DOM interno de la librería (no forma parte de
  // su API pública), así que queda envuelta en try/catch: si una futura
  // versión cambia esos nombres de clase, esto simplemente deja de aplicar
  // el atenuado en vez de romper la página.
  const deshabilitarDientesAusentes = () => {
    try {
      const teeth = initialStatusRef.current?.teeth;
      if (!teeth) return;

      const dientesAusentes = Object.entries(teeth)
        .filter(([, diente]) => diente?.toothSelection === 'none')
        .map(([numero]) => numero);

      if (dientesAusentes.length === 0) return;

      const arches = document.querySelectorAll('.perio-fullgrid-arch');
      arches.forEach((arch) => {
        dientesAusentes.forEach((numero) => {
          const header = arch.querySelector(`[data-perio-tooth-header="${numero}"]`);
          if (!header) return;
          const targetLeft = Math.round(header.getBoundingClientRect().left);
          [...arch.children].forEach((cell) => {
            if (Math.abs(Math.round(cell.getBoundingClientRect().left) - targetLeft) < 2) {
              cell.style.pointerEvents = 'none';
              cell.style.opacity = '0.35';
              cell.style.background = '#f1f5f9';
            }
          });
        });
      });
    } catch (error) {
      // Best-effort: si la librería cambió su estructura interna, no rompemos la página.
    }
  };

  // Hidratar el editor con los datos guardados una vez que PerioChart ya
  // está montado. PerioChart construye su grilla interna de forma asíncrona;
  // si llamamos a importStatus() antes de que exista en el DOM, la
  // hidratación se pierde en silencio (o revienta, ver más abajo). El motor
  // construye su grilla en `#toothGrid` (el mismo nodo que usa el
  // OdontogramShell oculto) — esperamos a que tenga hijos, igual patrón que
  // Odontograma.jsx.
  useEffect(() => {
    if (loading) return;

    if (!initialStatusRef.current) {
      hydratedRef.current = true;
      return;
    }

    const hydrateIfReady = () => {
      if (hydratedRef.current) return false;
      const grid = document.getElementById('toothGrid');
      if (grid && grid.children.length > 0) {
        hydratedRef.current = true;
        importStatus(initialStatusRef.current);
        requestAnimationFrame(() => requestAnimationFrame(deshabilitarDientesAusentes));
        return true;
      }
      return false;
    };

    if (hydrateIfReady()) return;

    const grid = document.getElementById('toothGrid');
    if (!grid) return;

    const observer = new MutationObserver(() => {
      if (hydrateIfReady()) observer.disconnect();
    });
    observer.observe(grid, { childList: true });

    return () => observer.disconnect();
  }, [loading]);

  const handleGuardarPeriodontograma = async () => {
    if (!paciente?.id) {
      setMessage('Error: No se pudo identificar al paciente');
      return;
    }

    setSaving(true);
    try {
      const statusChart = getStatusChart();

      await axios.post(buildApiUrl('periodontograma'), {
        pacienteId: paciente.id,
        fechaRegistro: new Date().toISOString().split('T')[0],
        datosPeriodontograma: statusChart,
        observaciones: observaciones || '',
      });

      setMessage('Periodontograma guardado exitosamente');
      setTimeout(() => setMessage(null), 3000);
    } catch (error) {
      setMessage('Error al guardar el periodontograma: ' + (error.response?.data?.error || error.message));
    } finally {
      setSaving(false);
    }
  };

  const handleRecargarPeriodontograma = async () => {
    if (!paciente?.id) {
      setMessage('Error: No se pudo identificar al paciente');
      return;
    }

    setLoading(true);
    try {
      await cargarPeriodontogramaMasReciente(paciente.id);
      hydratedRef.current = false;
      setMessage('Periodontograma recargado exitosamente');
      setTimeout(() => setMessage(null), 3000);
    } catch (error) {
      setMessage('Error al recargar el periodontograma');
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="periodontograma-loading">
        <div className="spinner"></div>
        <p>Cargando periodontograma...</p>
      </div>
    );
  }

  return (
    <div className="periodontograma-page">
      <div className="periodontograma-page-header">
        <h1>Periodontograma{paciente ? ` — ${paciente.nombre}` : ''}</h1>
      </div>

      {/* OdontogramShell debe estar montado (aunque oculto) para que
          PerioChart pueda hidratar/exportar: comparten el mismo motor de
          datos a nivel de módulo — PerioChart "inline" reemplaza visualmente
          al odontograma, pero no reemplaza su montaje. */}
      <div style={{ position: 'absolute', width: 1, height: 1, overflow: 'hidden', opacity: 0, pointerEvents: 'none' }}>
        <OdontogramShell language="es" numberingSystem="FDI" darkMode={false} themeConfig={AQUA_THEME} />
      </div>

      <div className="periodontograma-shell-wrapper" ref={shellRef}>
        <PerioChart inline language="es" themeConfig={AQUA_THEME} />
      </div>

      <div className="periodontograma-section">
        <div className="observaciones-panel">
          <h3>Observaciones</h3>
          <textarea
            value={observaciones}
            onChange={(e) => {
              setObservaciones(e.target.value);
              setMessage(null);
            }}
            placeholder="Agregar observaciones sobre el periodontograma..."
            rows="3"
            className="observaciones-textarea"
          />
        </div>
      </div>

      <div className="periodontograma-section">
        <div className="acciones-panel">
          <h3>Acciones</h3>
          <div className="acciones-buttons">
            <button
              className="btn-guardar"
              onClick={handleGuardarPeriodontograma}
              disabled={saving}
            >
              {saving ? 'Guardando...' : 'Guardar Cambios'}
            </button>
            <button
              className="btn-icon-text"
              onClick={handleRecargarPeriodontograma}
              type="button"
            >
              Recargar
            </button>
            <button
              className="btn-volver"
              onClick={() => window.history.back()}
            >
              Volver
            </button>
          </div>
          {message && (
            <div className={`message ${message.includes('Error') ? 'error' : 'success'}`}>
              {message}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default Periodontograma;
