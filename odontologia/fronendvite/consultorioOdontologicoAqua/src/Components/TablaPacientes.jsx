import React, { useEffect, useRef, useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { buildApiUrl } from '../config';
import MessageDisplay from './MessageDisplay';
import { generarPdfPaciente } from '../utils/generarPdfPaciente';
import './styles/TablaPacientes.css';
import BotonIntroduccion from './Introduccion/Introduccion';
import { PASOS_PACIENTES } from './Introduccion/pasos';

// Fichas del paciente: el botón abre la historia clínica, la flecha despliega
// odontograma, presupuesto y los tratamientos activos del paciente (cargados del
// plan de tratamiento). Periodoncia aparece solo si el paciente tiene ese tratamiento.
const FICHA_PRINCIPAL = { ruta: 'historia-clinica', nombre: 'Historia clínica' };
const OTRAS_FICHAS = [
  { ruta: 'odontograma', nombre: 'Odontograma' },
  { ruta: 'presupuesto', nombre: 'Presupuesto' },
];

// Tratamientos (en minúscula) que tienen una pantalla propia
const FICHAS_DE_TRATAMIENTO = {
  periodoncia: 'periodoncia',
  endodoncia: 'endodoncia',
  ortodoncia: 'ortodoncia',
};

function BotonFichas({ paciente, onAbrir }) {
  const [abierto, setAbierto] = useState(false);
  const [haciaArriba, setHaciaArriba] = useState(false);
  // null = todavía no se cargaron
  const [tratamientos, setTratamientos] = useState(null);
  const ref = useRef(null);

  const cargarTratamientos = async () => {
    try {
      const res = await axios.get(buildApiUrl(`tratamientos/paciente/${paciente.id}`));
      const lista = res.data?.tratamientos || res.data || [];
      setTratamientos(lista.filter((t) => t.activo));
    } catch {
      setTratamientos([]);
    }
  };

  const alternar = () => {
    if (!abierto) {
      if (ref.current) {
        // Alto aproximado del menú
        const espacioAbajo = window.innerHeight - ref.current.getBoundingClientRect().bottom;
        setHaciaArriba(espacioAbajo < 200);
      }
      cargarTratamientos();
    }
    setAbierto((a) => !a);
  };

  useEffect(() => {
    if (!abierto) return undefined;
    const alClickear = (e) => {
      if (!ref.current?.contains(e.target)) setAbierto(false);
    };
    const alTeclear = (e) => {
      if (e.key === 'Escape') setAbierto(false);
    };
    document.addEventListener('mousedown', alClickear);
    document.addEventListener('keydown', alTeclear);
    return () => {
      document.removeEventListener('mousedown', alClickear);
      document.removeEventListener('keydown', alTeclear);
    };
  }, [abierto]);

  const elegir = (ruta, extra) => {
    setAbierto(false);
    onAbrir(ruta, extra);
  };

  // Periodoncia y endodoncia tienen su propia ficha; el resto abre su plan de tratamiento
  const abrirTratamiento = (t) => {
    const nombre = t.nombre?.trim().toLowerCase();
    if (FICHAS_DE_TRATAMIENTO[nombre]) elegir(FICHAS_DE_TRATAMIENTO[nombre]);
    else elegir('historia-clinica', { abrirPlan: true });
  };

  return (
    <div className="fichas" ref={ref}>
      <button type="button" className="btn-ficha" onClick={() => onAbrir(FICHA_PRINCIPAL.ruta)}>
        {FICHA_PRINCIPAL.nombre}
      </button>
      <button
        type="button"
        className="btn-ficha btn-ficha-flecha"
        onClick={alternar}
        aria-haspopup="menu"
        aria-expanded={abierto}
        aria-label="Más fichas"
      >
        <svg width="10" height="6" viewBox="0 0 10 6" aria-hidden="true"><path d="M0 0l5 6 5-6z" fill="currentColor" /></svg>
      </button>
      {abierto && (
        <ul className={`fichas-menu${haciaArriba ? ' fichas-menu-arriba' : ''}`} role="menu">
          {OTRAS_FICHAS.map((f) => (
            <li key={f.ruta} role="none">
              <button type="button" role="menuitem" onClick={() => elegir(f.ruta)}>
                {f.nombre}
              </button>
            </li>
          ))}
          {tratamientos === null && (
            <li role="none" className="fichas-menu-separador"><span>Cargando...</span></li>
          )}
          {tratamientos?.length > 0 && (
            <>
              <li role="separator" className="fichas-menu-separador"><span>Tratamientos</span></li>
              {tratamientos.map((t) => (
                <li key={t.id} role="none">
                  <button type="button" role="menuitem" onClick={() => abrirTratamiento(t)}>
                    {t.nombre}
                  </button>
                </li>
              ))}
            </>
          )}
        </ul>
      )}
    </div>
  );
}

function TablaPacientes({ usuarioId }) {
  const [pacientes, setPacientes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [deletingId, setDeletingId] = useState(null);
  const [generatingPdfId, setGeneratingPdfId] = useState(null);
  const [searchTerm, setSearchTerm] = useState('');
  const [displayMessage, setDisplayMessage] = useState(null);
  const [messageType, setMessageType] = useState('info');
  const navigate = useNavigate();

  useEffect(() => {
    fetchPacientes();
  }, []);

  const fetchPacientes = async () => {
    setLoading(true);
    try {
      const response = await axios.get(buildApiUrl('pacientes'), {
        headers: {
          'Content-Type': 'application/json'
        }
      });
      setPacientes(response.data);
    } catch (error) {
      setDisplayMessage('Error al cargar los pacientes');
      setMessageType('error');
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = async () => {
    setLoading(true);
    try {
      const response = await axios.get(buildApiUrl('pacientes/buscar'), {
        params: {
          nombre: searchTerm || null,
          apellido: searchTerm || null,
          cedula: searchTerm || null,
        },
        headers: {
          'Content-Type': 'application/json'
        }
      });
      setPacientes(response.data);
      if (response.data.length === 0) {
        setDisplayMessage('No se encontraron pacientes con los criterios de búsqueda.');
        setMessageType('info');
      } else {
        setDisplayMessage(`Se encontraron ${response.data.length} pacientes.`);
        setMessageType('success');
      }
    } catch (error) {
      setDisplayMessage('Error al buscar pacientes.');
      setMessageType('error');
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (id) => {
    const confirmDelete = window.confirm('¿Está seguro que desea eliminar este paciente? Esta acción no se puede deshacer.');
    
    if (confirmDelete) {
      setDeletingId(id);
      try {
        await axios.delete(buildApiUrl(`pacientes/${id}`), {
          headers: {
            'Content-Type': 'application/json'
          }
        });
        setPacientes(pacientes.filter(p => p.id !== id));
        setDisplayMessage(null);
      } catch (error) {
        let errorMessage = 'Error al eliminar el paciente.';
        
        if (error.response) {
          switch (error.response.status) {
            case 404:
              errorMessage = 'El paciente no fue encontrado.';
              break;
            case 403:
              errorMessage = 'No tiene permisos para eliminar este paciente.';
              break;
            default:
              errorMessage = error.response.data?.message || errorMessage;
          }
        }
        
        setDisplayMessage(errorMessage);
        setMessageType('error');
      } finally {
        setDeletingId(null);
      }
    }
  };

  const handleEdit = (paciente) => {
    navigate(`/dashboard/pacientes/editar/${paciente.id}`, { state: { paciente } });
  };

  const abrirFicha = (ruta, paciente, extra = {}) => {
    navigate(`/dashboard/pacientes/${ruta}/${paciente.id}`, { state: { paciente, ...extra } });
  };

  const handleGenerarPdf = async (paciente) => {
    try {
      setGeneratingPdfId(paciente.id);
      await generarPdfPaciente(paciente);
    } catch (err) {
      setDisplayMessage('Error al generar el PDF. Intente nuevamente.');
      setMessageType('error');
    } finally {
      setGeneratingPdfId(null);
    }
  };

  const handleDismissMessage = () => {
    setDisplayMessage(null);
    setMessageType('info');
  };

  if (loading) return <div className="tabla-loading">Cargando pacientes...</div>;

  return (
    <div className="tabla-container">
      <MessageDisplay message={displayMessage} type={messageType} onDismiss={handleDismissMessage} />
      <div className="search-container">
        <input
          type="text"
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          placeholder="Buscar paciente por nombre, apellido o cédula..."
          className="search-input"
        />
        <button onClick={handleSearch} className="search-button">
          Buscar
        </button>
        <BotonIntroduccion pasos={PASOS_PACIENTES} />
      </div>

      <table className="tabla-pacientes">
        <thead>
          <tr>
            <th>Nombre</th>
            <th>Apellido</th>
            <th>Cédula</th>
            <th>Fecha</th>
            <th>Consulta</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          {pacientes.length === 0 ? (
            <tr>
              <td colSpan="6" className="celda-vacia">No hay pacientes registrados.</td>
            </tr>
          ) : (
            pacientes.map((p) => (
              <tr key={p.id}>
                <td className="celda-nombre" data-label="Nombre">{p.name}</td>
                <td className="celda-apellido" data-label="Apellido">{p.lastname}</td>
                <td data-label="Cédula">{p.ci}</td>
                <td data-label="Fecha">{p.releaseSummary}</td>
                <td data-label="Consulta">{p.diagnosis}</td>
                <td className="acciones-cell">
                  <BotonFichas paciente={p} onAbrir={(ruta, extra) => abrirFicha(ruta, p, extra)} />
                  <button
                    onClick={() => handleEdit(p)}
                    className="btn-editar"
                  >
                    Editar
                  </button>
                  <button
                    onClick={() => handleGenerarPdf(p)}
                    className="btn-pdf"
                    disabled={generatingPdfId === p.id}
                    title="Descargar expediente PDF"
                  >
                    {generatingPdfId === p.id ? 'Generando...' : 'Expediente'}
                  </button>
                  <button
                    onClick={() => handleDelete(p.id)}
                    className="btn-eliminar"
                    disabled={deletingId === p.id}
                  >
                    {deletingId === p.id ? 'Eliminando...' : 'Eliminar'}
                  </button>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}

export default TablaPacientes; 