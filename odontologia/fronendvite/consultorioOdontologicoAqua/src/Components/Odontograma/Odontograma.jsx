import React, { useState, useEffect, useRef } from 'react';
import { useParams, useLocation } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import { OdontogramShell, getStatusChart, importStatus } from 'react-advanced-odontogram';
import 'react-advanced-odontogram/style.css';
import './Odontograma.css';
import useEsMovil from '../../hooks/useEsMovil';

// Ancho de la columna de etiquetas del estado periodontal en el celular
// (la librería la fija en 220px inline y deja ver un solo diente).
const ANCHO_ETIQUETAS_MOVIL = '112px';

const AQUA_THEME = {
  colors: {
    accent: '#06b6d4',
    accent2: '#0891b2',
  },
};

const Odontograma = () => {
  const { id } = useParams();
  const location = useLocation();

  const [paciente, setPaciente] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState(null);
  const [observaciones, setObservaciones] = useState('');

  // El motor de react-advanced-odontogram vive fuera de React (singleton a
  // nivel de módulo); guardamos el payload guardado y lo hidratamos recién
  // cuando OdontogramShell ya está montado.
  const initialStatusRef = useRef(null);
  const hydratedRef = useRef(false);
  const shellRef = useRef(null);
  const esMovil = useEsMovil();

  // En el celular achicamos la primera columna de la grilla periodontal.
  // La librería escribe grid-template-columns inline y lo regenera, así que
  // lo corregimos cada vez que cambia.
  useEffect(() => {
    const shell = shellRef.current;
    if (!esMovil || !shell) return undefined;

    const ajustar = () => {
      shell.querySelectorAll('.perio-fullgrid-arch').forEach((arch) => {
        const cols = arch.style.gridTemplateColumns;
        if (cols && !cols.startsWith(ANCHO_ETIQUETAS_MOVIL)) {
          arch.style.gridTemplateColumns = cols.replace(/^\S+/, ANCHO_ETIQUETAS_MOVIL);
        }
      });
    };
    ajustar();
    const observer = new MutationObserver(ajustar);
    observer.observe(shell, { subtree: true, childList: true, attributes: true, attributeFilter: ['style'] });
    return () => observer.disconnect();
  }, [esMovil, loading]);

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

        await cargarOdontogramaMasReciente(pacienteData.id);
      } catch (error) {
        setMessage('Error al cargar los datos del paciente');
      } finally {
        setLoading(false);
      }
    };

    fetchPacienteData();
  }, [id, location.state]);

  const cargarOdontogramaMasReciente = async (pacienteId) => {
    try {
      const response = await axios.get(buildApiUrl(`odontogramas/paciente/${pacienteId}/reciente`));
      const odontograma = response.data;

      setObservaciones(odontograma?.observaciones || '');
      initialStatusRef.current = odontograma?.datosDientes || null;
    } catch (error) {
      // Sin odontograma guardado todavía: no es un error, se parte en blanco.
      initialStatusRef.current = null;
      setObservaciones('');
    }
  };

  // Hidratar el editor con los datos guardados una vez que ya está montado.
  // OdontogramShell construye la grilla de dientes (#toothGrid) de forma
  // asíncrona (carga SVGs por diente); si llamamos a importStatus() antes de
  // que esos tiles existan en el DOM, la hidratación se pierde en silencio.
  // Por eso esperamos a que #toothGrid tenga hijos antes de importar.
  useEffect(() => {
    if (loading || hydratedRef.current || !initialStatusRef.current) return;

    const hydrateIfReady = () => {
      if (hydratedRef.current) return false;
      const grid = document.getElementById('toothGrid');
      if (grid && grid.children.length > 0) {
        hydratedRef.current = true;
        importStatus(initialStatusRef.current);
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

  const handleSaveChanges = async () => {
    if (!paciente?.id) {
      setMessage('Error: No se pudo identificar al paciente');
      return;
    }

    setSaving(true);
    try {
      const statusChart = getStatusChart();

      await axios.post(buildApiUrl('odontogramas'), {
        pacienteId: paciente.id,
        tipoDenticion: 'permanente',
        datosDientes: statusChart,
        observaciones: observaciones || 'Odontograma actualizado',
      });

      setMessage('Odontograma guardado exitosamente');
      setTimeout(() => setMessage(null), 3000);
    } catch (error) {
      setMessage('Error al guardar el odontograma: ' + (error.response?.data || error.message));
    } finally {
      setSaving(false);
    }
  };

  const handleRecargarOdontograma = async () => {
    if (!paciente?.id) {
      setMessage('Error: No se pudo identificar al paciente');
      return;
    }

    setLoading(true);
    try {
      await cargarOdontogramaMasReciente(paciente.id);
      hydratedRef.current = false;
      setMessage('Odontograma recargado exitosamente');
      setTimeout(() => setMessage(null), 3000);
    } catch (error) {
      setMessage('Error al recargar el odontograma');
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="odontograma-loading">
        <div className="spinner"></div>
        <p>Cargando odontograma...</p>
      </div>
    );
  }

  return (
    <div className="odontograma-page">
      <div className="odontograma-page-header">
        <h1>Odontograma{paciente ? ` — ${paciente.nombre}` : ''}</h1>
      </div>

      <div className="odontograma-shell-wrapper" ref={shellRef}>
        <OdontogramShell
          language="es"
          numberingSystem="FDI"
          darkMode={false}
          themeConfig={AQUA_THEME}
          enableNotes
        />
      </div>

      <div className="odontograma-section">
        <div className="observaciones-panel">
          <h3>Observaciones</h3>
          <textarea
            value={observaciones}
            onChange={(e) => {
              setObservaciones(e.target.value);
              setMessage(null);
            }}
            placeholder="Agregar observaciones sobre el odontograma..."
            rows="3"
            className="observaciones-textarea"
          />
        </div>
      </div>

      <div className="odontograma-section">
        <div className="acciones-panel">
          <h3>Acciones</h3>
          <div className="acciones-buttons">
            <button
              className="btn-guardar"
              onClick={handleSaveChanges}
              disabled={saving}
            >
              {saving ? 'Guardando...' : 'Guardar Cambios'}
            </button>
            <button
              className="btn-icon-text"
              onClick={handleRecargarOdontograma}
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

export default Odontograma;
