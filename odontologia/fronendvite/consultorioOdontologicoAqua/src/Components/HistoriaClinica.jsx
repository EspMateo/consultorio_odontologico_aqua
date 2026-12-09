import React, { useState, useEffect, useCallback, useRef } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../config';
import './styles/HistoriaClinica.css';
import PlanTratamiento from './PlanTratamiento';
import DiagnosticoPronostico from './DiagnosticoPronostico';
import AnexosHistoria from './Anexos/AnexosHistoria';
import HistorialHistorias from './Historial/HistorialHistorias';
import { AREAS_TRABAJADAS } from './Historial/areasTrabajadas';
import BotonIntroduccion from './Introduccion/Introduccion';
import { PASOS_HISTORIA_CLINICA } from './Introduccion/pasos';


// Secciones del formulario, en orden, para la barra de navegación
const SECCIONES_HC = [
  { id: 'hc-trabajo', titulo: 'Trabajo realizado' },
  { id: 'hc-motivo', titulo: 'Motivo' },
  { id: 'hc-antecedentes', titulo: 'Antecedentes' },
  { id: 'hc-higiene', titulo: 'Higiene' },
  { id: 'hc-consumo', titulo: 'Hábitos' },
  { id: 'hc-apreciacion', titulo: 'Apreciación' },
  { id: 'hc-regional', titulo: 'Examen regional' },
  { id: 'hc-local', titulo: 'Examen local' },
  { id: 'hc-anexos', titulo: 'Anexos' },
];

const irASeccion = (id) => {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
};

// Barra de secciones con flechas para desplazarla cuando no entra en el ancho
const NavSecciones = () => {
  const navRef = useRef(null);
  const [puede, setPuede] = useState({ izq: false, der: false });

  const actualizar = useCallback(() => {
    const nav = navRef.current;
    if (!nav) return;
    setPuede({
      izq: nav.scrollLeft > 2,
      der: nav.scrollLeft + nav.clientWidth < nav.scrollWidth - 2,
    });
  }, []);

  useEffect(() => {
    actualizar();
    const nav = navRef.current;
    const observador = new ResizeObserver(actualizar);
    if (nav) observador.observe(nav);
    return () => observador.disconnect();
  }, [actualizar]);

  const mover = (sentido) => {
    const nav = navRef.current;
    nav?.scrollBy({ left: sentido * nav.clientWidth * 0.7, behavior: 'smooth' });
  };

  return (
    <div className="hc-secciones-barra">
      <button
        type="button"
        className="hc-secciones-flecha"
        onClick={() => mover(-1)}
        disabled={!puede.izq}
        aria-label="Secciones anteriores"
      >
        ‹
      </button>
      <nav
        ref={navRef}
        className="hc-secciones-nav"
        aria-label="Secciones de la historia clínica"
        onScroll={actualizar}
      >
        {SECCIONES_HC.map(({ id, titulo }) => (
          <button key={id} type="button" className="hc-secciones-btn" onClick={() => irASeccion(id)}>
            {titulo}
          </button>
        ))}
      </nav>
      <button
        type="button"
        className="hc-secciones-flecha"
        onClick={() => mover(1)}
        disabled={!puede.der}
        aria-label="Más secciones"
      >
        ›
      </button>
    </div>
  );
};


// "2026-11-30" -> "30/11/2026". new Date("2026-11-30") la toma como UTC y en
// Uruguay muestra el día anterior; por eso se arma a mano.
const formatearFecha = (fecha) => {
  const [a, m, d] = String(fecha).slice(0, 10).split('-');
  return `${d}/${m}/${a}`;
};

// Clave única de una consulta en el selector (cita, o historia vieja sin cita)
const claveConsulta = (c) => (c.citaId ? `c${c.citaId}` : `h${c.historiaId}`);

// Campos de antecedentes: casi nunca cambian entre consultas, así que una
// historia nueva arranca con los de la última historia del paciente
const CAMPOS_ANTECEDENTES = [
  'tieneEnfermedades', 'noTieneEnfermedades', 'enfermedadesActuales',
  'alergias', 'alergiasDetalle', 'tomaMedicamentos', 'noTomaMedicamentos',
  'medicamentos', 'posologia', 'tomaBifosfonatos', 'enTratamiento', 'antecedentesFamiliares',
];

const HistoriaClinica = () => {
  const navigate = useNavigate();
  const location = useLocation();
  
  // Estados principales
  const [pacienteSeleccionado, setPacienteSeleccionado] = useState(location.state?.paciente || null);
  const [pacientes, setPacientes] = useState([]);
  const [consultas, setConsultas] = useState([]);
  const [consultaSel, setConsultaSel] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState(null);
  const [messageType, setMessageType] = useState('info'); // 'success', 'error', 'info'
  // Desde la tabla de pacientes se puede llegar con el plan de tratamiento ya abierto
  const [showPlanTratamiento, setShowPlanTratamiento] = useState(Boolean(location.state?.abrirPlan));
  const [showDiagnosticoPronostico, setShowDiagnosticoPronostico] = useState(false);

  // Función para mostrar mensajes
  const showMessage = (msg, type = 'info', duration = 5000) => {
    setMessage(msg);
    setMessageType(type);
    
    const displayDuration = duration;
    
    if (displayDuration > 0) {
      setTimeout(() => {
        setMessage(null);
        setMessageType('info');
      }, displayDuration);
    }
  };

  // Estados del formulario
  const [formData, setFormData] = useState({
    trabajoRealizado: '',
    motivoConsulta: '',
    cepilladoDental: '',
    cepilladoEncias: '',
    cepilladoLingual: '',
    observacionesHigienicas: '',
    usaHiloDental: false,
    higieneProtesica: false,
    fumador: false,
    consumeCafe: false,
    consumeTe: false,
    consumeMate: false,
    consumeAlcohol: false,
    consumeDrogas: false,
    tieneEnfermedades: false,
    noTieneEnfermedades: true,
    enfermedadesActuales: '',
    alergias: false,
    alergiasDetalle: '',
    tomaMedicamentos: false,
    noTomaMedicamentos: true,
    medicamentos: '',
    posologia: '',
    tomaBifosfonatos: false,
    antecedentesFamiliares: '',
    enTratamiento: false,
    apreciacionGeneral: {
      lucido: false,
      apiretico: false,
      colaborador: false,
      ambulatorio: false
    },
    apreciacionGeneralDetalle: '',
    examenRegional: {
      facies: false,
      cuello: false,
      ganglios: false,
      atm: false,
      macizoFacial: false,
      mandibula: false,
      musculos: false,
      meso: false,
      dolico: false,
      braqui: false
    },
    examenRegionalDetalle: '',
    continenteAlteraciones: false,
    continenteOpciones: {
      esfinterOralAnterior: false,
      mejillas: false,
      paladar: false,
      pisoDeBoca: false,
      esfinterOralPosterior: false
    },
    contenidoAlteraciones: false,
    contenidoOpciones: {
      lenguaDorso: false,
      lenguaVientre: false,
      lenguaBordes: false,
      lenguaFrenillo: false,
      saliva: false,
      rebordesResiduales: false,
      bridasyFrenillos: false
    }
  });

  // Cargar pacientes al montar el componente
  useEffect(() => {
    if (!pacienteSeleccionado) {
      cargarPacientes();
    }
  }, []);

  // Cargar las consultas (citas) cuando se selecciona un paciente
  useEffect(() => {
    if (pacienteSeleccionado?.id) {
      cargarConsultas();
    }
  }, [pacienteSeleccionado]);

  // Forzar re-render cuando se actualiza formData
  useEffect(() => {
    // FormData actualizado
  }, [formData]);

  const cargarPacientes = async () => {
    try {
      const response = await axios.get(buildApiUrl('pacientes'));
      setPacientes(response.data);
    } catch (error) {
      showMessage('Error al cargar pacientes', 'error');
    }
  };

  // Carga las consultas del paciente y abre la pedida (o la más reciente)
  const cargarConsultas = async (claveElegir) => {
    try {
      const response = await axios.get(buildApiUrl(`historia-clinica/paciente/${pacienteSeleccionado.id}/consultas`));
      const lista = Array.isArray(response.data) ? response.data : [];
      setConsultas(lista);
      const elegida = lista.find((c) => claveConsulta(c) === claveElegir) || lista[0];
      if (elegida) {
        await abrirConsulta(elegida);
      } else {
        setConsultaSel('');
        limpiarDatos();
      }
    } catch (error) {
      const errorMsg = error.response?.data?.error || error.message || 'Error al cargar las consultas';
      showMessage(errorMsg, 'error');
      setConsultas([]);
    }
  };

  const abrirConsulta = async (consulta) => {
    setConsultaSel(claveConsulta(consulta));
    setLoading(true);
    try {
      if (consulta.historiaId) {
        const response = await axios.get(buildApiUrl(`historia-clinica/${consulta.historiaId}`));
        cargarDatosEnFormulario(response.data);
      } else {
        await prepararHistoriaNueva(consulta);
      }
    } catch (error) {
      const errorMsg = error.response?.data?.error || error.message || 'Error al cargar la historia clínica';
      showMessage(errorMsg, 'error');
      limpiarDatos();
    } finally {
      setLoading(false);
    }
  };

  // Cita sin historia: formulario en blanco con el motivo de la cita y los
  // antecedentes de la última historia del paciente
  const prepararHistoriaNueva = async (consulta) => {
    limpiarDatos();
    try {
      const response = await axios.get(buildApiUrl(`historia-clinica/paciente/${pacienteSeleccionado.id}/reciente`));
      if (response.data?.id) cargarDatosEnFormulario(response.data);
    } catch {
      // sin historias previas: queda todo en blanco
    }
    setFormData((prev) => {
      const vacio = formularioVacio();
      CAMPOS_ANTECEDENTES.forEach((campo) => { vacio[campo] = prev[campo]; });
      vacio.motivoConsulta = consulta.motivo && consulta.motivo !== 'Atención sin turno' ? consulta.motivo : '';
      return vacio;
    });
  };

  // "Ver" en el historial: abre esa historia en el formulario
  const verHistoria = async (historia) => {
    const consulta = consultas.find((c) => c.historiaId === historia.id);
    if (!consulta) return;
    await abrirConsulta(consulta);
    irASeccion('hc-trabajo');
  };

  // Área del historial: abre esa pestaña en la fecha de la consulta
  const abrirArea = (area, fecha) => {
    const ruta = AREAS_TRABAJADAS[area]?.ruta;
    if (ruta) {
      navigate(`/dashboard/pacientes/${ruta}/${pacienteSeleccionado.id}`, {
        state: { paciente: pacienteSeleccionado, fecha },
      });
    } else if (area === 'DIAGNOSTICO') {
      setShowDiagnosticoPronostico(true);
    } else if (area === 'PLAN_TRATAMIENTO') {
      setShowPlanTratamiento(true);
    } else if (area === 'ANEXOS') {
      irASeccion('hc-anexos');
    }
  };

  const handleConsultaChange = async (e) => {
    const valor = e.target.value;
    if (valor === 'sin-turno') {
      setLoading(true);
      try {
        const response = await axios.post(buildApiUrl(`historia-clinica/paciente/${pacienteSeleccionado.id}/consulta-sin-turno`));
        await cargarConsultas(claveConsulta(response.data));
        setMessage(null);
      } catch (error) {
        const errorMsg = error.response?.data?.error || error.message || 'No se pudo crear la consulta';
        showMessage(errorMsg, 'error');
      } finally {
        setLoading(false);
      }
      return;
    }
    const consulta = consultas.find((c) => claveConsulta(c) === valor);
    if (consulta) abrirConsulta(consulta);
  };

  const cargarDatosEnFormulario = (data) => {
    // Asignar datos directamente como en Periodoncia
    setFormData({
      trabajoRealizado: data.trabajoRealizado || '',
      motivoConsulta: data.motivoConsulta || '',
      cepilladoDental: data.cepilladoDental || '',
      cepilladoEncias: data.cepilladoEncias || '',
      cepilladoLingual: data.cepilladoLingual || '',
      observacionesHigienicas: data.observacionesHigienicas || '',
      usaHiloDental: data.usaHiloDental === true || data.usaHiloDental === 1,
      higieneProtesica: data.higieneProtesica === true || data.higieneProtesica === 1,
      fumador: data.fumador === true || data.fumador === 1,
      consumeCafe: data.consumeCafe === true || data.consumeCafe === 1,
      consumeTe: data.consumeTe === true || data.consumeTe === 1,
      consumeMate: data.consumeMate === true || data.consumeMate === 1,
      consumeAlcohol: data.consumeAlcohol === true || data.consumeAlcohol === 1,
      consumeDrogas: data.consumeDrogas === true || data.consumeDrogas === 1,
      tieneEnfermedades: data.enfermedadesActuales && data.enfermedadesActuales.trim() !== '',
      noTieneEnfermedades: !(data.enfermedadesActuales && data.enfermedadesActuales.trim() !== ''),
      enfermedadesActuales: data.enfermedadesActuales || '',
      alergias: data.alergias && data.alergias.trim() !== '',
      alergiasDetalle: data.alergias || '',
      tomaMedicamentos: data.medicamentos && data.medicamentos.trim() !== '',
      noTomaMedicamentos: !(data.medicamentos && data.medicamentos.trim() !== ''),
      medicamentos: data.medicamentos || '',
      posologia: data.posologia || '',
      tomaBifosfonatos: data.tomaBifosfonatos === true || data.tomaBifosfonatos === 1,
      antecedentesFamiliares: data.antecedentesFamiliares || '',
      enTratamiento: data.enTratamiento === true || data.enTratamiento === 1,
      apreciacionGeneral: {
        lucido: data.apreciacionGeneral?.includes('Lúcido') || false,
        apiretico: data.apreciacionGeneral?.includes('Apirético') || false,
        colaborador: data.apreciacionGeneral?.includes('Colaborador') || false,
        ambulatorio: data.apreciacionGeneral?.includes('Ambulatorio') || false
      },
      apreciacionGeneralDetalle: data.apreciacionGeneralDetalle || '',
      examenRegional: {
        facies: data.examenRegional?.includes('Facies') || false,
        cuello: data.examenRegional?.includes('Cuello') || false,
        ganglios: data.examenRegional?.includes('Ganglios') || false,
        atm: data.examenRegional?.includes('ATM') || false,
        macizoFacial: data.examenRegional?.includes('Macizo facial') || false,
        mandibula: data.examenRegional?.includes('Mandíbula') || false,
        musculos: data.examenRegional?.includes('Músculos') || false,
        meso: data.examenRegional?.includes('Meso') || false,
        dolico: data.examenRegional?.includes('Dólico') || false,
        braqui: data.examenRegional?.includes('Braqui') || false
      },
      examenRegionalDetalle: data.examenRegionalDetalle || '',
      continenteAlteraciones: data.examenLocal && data.examenLocal.trim() !== '',
      continenteOpciones: {
        esfinterOralAnterior: data.examenLocal?.includes('Esfínter oral anterior') || false,
        mejillas: data.examenLocal?.includes('Mejillas') || false,
        paladar: data.examenLocal?.includes('Paladar') || false,
        pisoDeBoca: data.examenLocal?.includes('Piso de boca') || false,
        esfinterOralPosterior: data.examenLocal?.includes('Esfínter oral posterior') || false
      },
      contenidoAlteraciones: false,
      contenidoOpciones: {
        lenguaDorso: false,
        lenguaVientre: false,
        lenguaBordes: false,
        lenguaFrenillo: false,
        saliva: false,
        rebordesResiduales: false,
        bridasyFrenillos: false
      }
    });
  };

  const formularioVacio = () => ({
      trabajoRealizado: '',
        motivoConsulta: '',
      cepilladoDental: '',
      cepilladoEncias: '',
      cepilladoLingual: '',
      observacionesHigienicas: '',
      usaHiloDental: false,
      higieneProtesica: false,
      fumador: false,
      consumeCafe: false,
      consumeTe: false,
      consumeMate: false,
      consumeAlcohol: false,
      consumeDrogas: false,
      tieneEnfermedades: false,
      noTieneEnfermedades: true,
      enfermedadesActuales: '',
      alergias: false,
      alergiasDetalle: '',
      tomaMedicamentos: false,
      noTomaMedicamentos: true,
      medicamentos: '',
      posologia: '',
      tomaBifosfonatos: false,
      antecedentesFamiliares: '',
      enTratamiento: false,
      apreciacionGeneral: {
        lucido: false,
        apiretico: false,
        colaborador: false,
        ambulatorio: false
      },
      apreciacionGeneralDetalle: '',
      examenRegional: {
        facies: false,
        cuello: false,
        ganglios: false,
        atm: false,
        macizoFacial: false,
        mandibula: false,
        musculos: false,
        meso: false,
        dolico: false,
        braqui: false
      },
      examenRegionalDetalle: '',
      continenteAlteraciones: false,
      continenteOpciones: {
        esfinterOralAnterior: false,
        mejillas: false,
        paladar: false,
        pisoDeBoca: false,
        esfinterOralPosterior: false
      },
      contenidoAlteraciones: false,
      contenidoOpciones: {
        lenguaDorso: false,
        lenguaVientre: false,
        lenguaBordes: false,
        lenguaFrenillo: false,
        saliva: false,
        rebordesResiduales: false,
        bridasyFrenillos: false
      }
  });

  const limpiarDatos = () => {
    setFormData(formularioVacio());
  };

  const handlePacienteChange = (pacienteId) => {
    const paciente = pacientes.find(p => p.id == pacienteId);
    setPacienteSeleccionado(paciente);
    setConsultas([]);
    setConsultaSel('');
    limpiarDatos();
  };

  const handleInputChange = (field, value) => {
    setFormData(prev => ({ ...prev, [field]: value }));
  };

  const handleCheckboxChange = (field) => (event) => {
    setFormData(prev => ({ ...prev, [field]: event.target.checked }));
  };

  const handleApreciacionGeneralChange = (field) => (event) => {
    setFormData(prev => ({
      ...prev,
      apreciacionGeneral: {
        ...prev.apreciacionGeneral,
        [field]: event.target.checked
      }
    }));
  };

  const handleExamenRegionalChange = (field) => (event) => {
    setFormData(prev => ({
      ...prev,
      examenRegional: {
        ...prev.examenRegional,
        [field]: event.target.checked
      }
    }));
  };

  const handleContinenteOpcionesChange = (field) => (event) => {
    setFormData(prev => ({
      ...prev,
      continenteOpciones: {
        ...prev.continenteOpciones,
        [field]: event.target.checked
      }
    }));
  };

  const handleContenidoOpcionesChange = (field) => (event) => {
    setFormData(prev => ({
      ...prev,
      contenidoOpciones: {
        ...prev.contenidoOpciones,
        [field]: event.target.checked
      }
    }));
  };

  const buildApreciacionGeneral = () => {
    const apreciaciones = [];
    if (formData.apreciacionGeneral.lucido) apreciaciones.push('Lúcido');
    if (formData.apreciacionGeneral.apiretico) apreciaciones.push('Apirético');
    if (formData.apreciacionGeneral.colaborador) apreciaciones.push('Colaborador');
    if (formData.apreciacionGeneral.ambulatorio) apreciaciones.push('Ambulatorio');
    return apreciaciones.join(', ');
  };

  const buildExamenRegional = () => {
    const examenes = [];
    if (formData.examenRegional.facies) examenes.push('Facies');
    if (formData.examenRegional.cuello) examenes.push('Cuello');
    if (formData.examenRegional.ganglios) examenes.push('Ganglios');
    if (formData.examenRegional.atm) examenes.push('ATM');
    if (formData.examenRegional.macizoFacial) examenes.push('Macizo facial');
    if (formData.examenRegional.mandibula) examenes.push('Mandíbula');
    if (formData.examenRegional.musculos) examenes.push('Músculos');
    if (formData.examenRegional.meso) examenes.push('Meso');
    if (formData.examenRegional.dolico) examenes.push('Dólico');
    if (formData.examenRegional.braqui) examenes.push('Braqui');
    return examenes.join(', ');
  };

  const buildExamenLocal = () => {
    if (!formData.continenteAlteraciones) return '';
    
    const continenteItems = [];
    if (formData.continenteOpciones.esfinterOralAnterior) continenteItems.push('Esfínter oral anterior');
    if (formData.continenteOpciones.mejillas) continenteItems.push('Mejillas');
    if (formData.continenteOpciones.paladar) continenteItems.push('Paladar');
    if (formData.continenteOpciones.pisoDeBoca) continenteItems.push('Piso de boca');
    if (formData.continenteOpciones.esfinterOralPosterior) continenteItems.push('Esfínter oral posterior');
    return `Continente alterado: ${continenteItems.join(', ')}`;
  };

  const handleGuardar = async () => {
    if (!pacienteSeleccionado) {
      showMessage('Por favor seleccione un paciente', 'error');
      return;
    }

    const consulta = consultas.find((c) => claveConsulta(c) === consultaSel);
    if (!consulta) {
      showMessage('Elegí la consulta (cita) a la que corresponde la historia', 'error');
      return;
    }

    if (!formData.antecedentesFamiliares?.trim()) {
      showMessage('Los antecedentes son obligatorios. Si no tiene, escriba "Sin antecedentes".', 'error');
      irASeccion('hc-antecedentes');
      document.getElementById('hc-antecedentes-texto')?.focus({ preventScroll: true });
      return;
    }

    setLoading(true);
    try {
      const historiaClinicaData = {
        paciente: { id: pacienteSeleccionado.id },
        trabajoRealizado: formData.trabajoRealizado,
        motivoConsulta: formData.motivoConsulta,
        cepilladoDental: formData.cepilladoDental,
        cepilladoEncias: formData.cepilladoEncias,
        cepilladoLingual: formData.cepilladoLingual,
        observacionesHigienicas: formData.observacionesHigienicas,
        usaHiloDental: formData.usaHiloDental,
        higieneProtesica: formData.higieneProtesica,
        fumador: formData.fumador,
        consumeCafe: formData.consumeCafe,
        consumeTe: formData.consumeTe,
        consumeMate: formData.consumeMate,
        consumeAlcohol: formData.consumeAlcohol,
        consumeDrogas: formData.consumeDrogas,
        enfermedadesActuales: formData.tieneEnfermedades ? formData.enfermedadesActuales : '',
        medicamentos: formData.tomaMedicamentos ? formData.medicamentos : '',
        alergias: formData.alergias ? formData.alergiasDetalle : '',
        posologia: formData.posologia,
        antecedentesFamiliares: formData.antecedentesFamiliares,
        enTratamiento: formData.enTratamiento,
        tomaBifosfonatos: formData.tomaBifosfonatos,
        apreciacionGeneral: buildApreciacionGeneral(),
        apreciacionGeneralDetalle: formData.apreciacionGeneralDetalle,
        examenRegional: buildExamenRegional(),
        examenRegionalDetalle: formData.examenRegionalDetalle,
        examenLocal: buildExamenLocal(),
        examenLocalDetalle: ''
        // El doctor se asigna en el backend a partir del usuario autenticado (JWT)
      };

      // Cita: el backend crea la historia o actualiza la que ya tiene esa cita.
      // Historia vieja sin cita: se actualiza esa misma.
      await (consulta.citaId
        ? await axios.post(buildApiUrl('historia-clinica'), { ...historiaClinicaData, citaId: consulta.citaId })
        : await axios.put(buildApiUrl(`historia-clinica/${consulta.historiaId}`), historiaClinicaData));
      
      setMessage(null);
      
      // Recargar para que la consulta quede marcada con su historia
      await cargarConsultas(claveConsulta(consulta));

    } catch (error) {
      const errorMsg = error.response?.data?.error || error.message || 'Error al guardar la historia clínica';
      showMessage(errorMsg, 'error');
    } finally {
      setLoading(false);
    }
  };

  const handlePlanTratamiento = () => {
    setShowPlanTratamiento(true);
  };

  const handleClosePlanTratamiento = () => {
    setShowPlanTratamiento(false);
  };

  const handleDiagnosticoPronostico = () => {
    setShowDiagnosticoPronostico(true);
  };

  const handleCloseDiagnosticoPronostico = () => {
    setShowDiagnosticoPronostico(false);
  };

  return (
    <div className="historia-clinica-container">
      <div className="historia-clinica-header">
        <div className="titulo-con-intro">
          <h1>Historia Clínica{pacienteSeleccionado ? ` — ${pacienteSeleccionado.name} ${pacienteSeleccionado.lastname}` : ''}</h1>
          <BotonIntroduccion pasos={PASOS_HISTORIA_CLINICA} />
        </div>
      </div>
      
      {message && (
        <div className={`message ${messageType}`}>
          {message}
        </div>
      )}
      
      <div className="historia-clinica-content">
        {loading && (
          <div className="loading-overlay">
            <div className="loading-spinner"></div>
            <p>Cargando datos...</p>
          </div>
        )}
        
        <div className="historia-form-section">
          {/* Historial de todas las historias del paciente */}
          {pacienteSeleccionado && (
            <HistorialHistorias
              pacienteId={pacienteSeleccionado.id}
              recargar={consultas}
              actualId={consultas.find((c) => claveConsulta(c) === consultaSel)?.historiaId}
              onVer={verHistoria}
              onArea={abrirArea}
            />
          )}

          {/* Selección de paciente y fecha */}
          <div className="paciente-fecha-row">
            {!pacienteSeleccionado && (
              <div className="form-group">
                <label>Paciente:</label>
                <select 
                  onChange={(e) => handlePacienteChange(e.target.value)}
                  className="form-select"
                >
                  <option value="">Seleccionar paciente</option>
                  {pacientes.map(paciente => (
                    <option key={paciente.id} value={paciente.id}>
                      {paciente.name} {paciente.lastname}
                    </option>
                  ))}
                </select>
              </div>
            )}
            
            {pacienteSeleccionado && (
              <div className="form-group">
                <label>Paciente:</label>
                <span className="paciente-info">{pacienteSeleccionado.name} {pacienteSeleccionado.lastname}</span>
              </div>
            )}

            <div className="form-group">
              <label>Consulta:</label>
              <select
                value={consultaSel}
                onChange={handleConsultaChange}
                className="form-select"
                disabled={!pacienteSeleccionado}
              >
                {consultas.length === 0 && (
                  <option value="">Sin citas hasta hoy</option>
                )}
                {consultas.map((c) => (
                  <option key={claveConsulta(c)} value={claveConsulta(c)}>
                    {formatearFecha(c.fecha)} {c.hora} · {c.motivo || 'Sin motivo'}{c.historiaId ? ' (con historia)' : ''}
                  </option>
                ))}
                <option value="sin-turno">+ Atención sin turno (ahora)</option>
              </select>
            </div>
          </div>

          {/* Botones de Plan de Tratamiento y Diagnóstico */}
          {pacienteSeleccionado && (
            <div className="acciones-botones-section">
              <button 
                className="btn-plan-tratamiento"
                onClick={handlePlanTratamiento}
                disabled={loading}
              >
                Plan de Tratamiento
              </button>
              <button
                className="btn-diagnostico-pronostico"
                onClick={handleDiagnosticoPronostico}
                disabled={loading}
              >
                Diagnóstico y Pronóstico
              </button>
            </div>
          )}


          {/* Navegación entre secciones */}
          <NavSecciones />

          {/* Qué se le hizo en esta consulta */}
          <div className="section" id="hc-trabajo">
            <h3>Trabajo realizado</h3>
            <div className="form-group">
              <label htmlFor="hc-trabajo-texto">Qué se le hizo al paciente en esta consulta:</label>
              <textarea
                id="hc-trabajo-texto"
                value={formData.trabajoRealizado}
                onChange={(e) => handleInputChange('trabajoRealizado', e.target.value)}
                rows="3"
                maxLength={5000}
                className="form-textarea"
              />
            </div>
          </div>

          {/* Información Personal */}
          <div className="section" id="hc-motivo">
            <h3>Información Personal</h3>
            <div className="form-group">
              <label>Motivo de consulta:</label>
              <textarea
                value={formData.motivoConsulta}
                onChange={(e) => handleInputChange('motivoConsulta', e.target.value)}
                placeholder="Describa el motivo de la consulta"
                rows="3"
                className="form-textarea"
              />
            </div>
          </div>

          {/* Antecedentes Médicos */}
          <div className="section" id="hc-antecedentes">
            <h3>Antecedentes <span className="campo-obligatorio">*</span></h3>
            
            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.tieneEnfermedades}
                  onChange={(e) => {
                    setFormData(prev => ({
                      ...prev,
                      tieneEnfermedades: e.target.checked,
                      noTieneEnfermedades: !e.target.checked
                    }));
                  }}
                />
                Tiene enfermedades
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.noTieneEnfermedades}
                  onChange={(e) => {
                    setFormData(prev => ({
                      ...prev,
                      noTieneEnfermedades: e.target.checked,
                      tieneEnfermedades: !e.target.checked
                    }));
                  }}
                />
                No tiene enfermedades
              </label>
            </div>

            {formData.tieneEnfermedades && (
              <div className="form-group">
                <label>Enfermedades actuales:</label>
                <textarea
                  value={formData.enfermedadesActuales}
                  onChange={(e) => handleInputChange('enfermedadesActuales', e.target.value)}
                  placeholder="Describa las enfermedades actuales"
                  rows="3"
                  className="form-textarea"
                />
              </div>
            )}

            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.alergias}
                  onChange={handleCheckboxChange('alergias')}
                />
                Alergias
              </label>
            </div>

            {formData.alergias && (
              <div className="form-group">
                <label>Especificar Alergias:</label>
                <textarea
                  value={formData.alergiasDetalle}
                  onChange={(e) => handleInputChange('alergiasDetalle', e.target.value)}
                  placeholder="Detalle las alergias"
                  rows="3"
                  className="form-textarea"
                />
              </div>
            )}

            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.tomaMedicamentos}
                  onChange={(e) => {
                    setFormData(prev => ({
                      ...prev,
                      tomaMedicamentos: e.target.checked,
                      noTomaMedicamentos: !e.target.checked
                    }));
                  }}
                />
                Toma medicaciones
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.noTomaMedicamentos}
                  onChange={(e) => {
                    setFormData(prev => ({
                      ...prev,
                      noTomaMedicamentos: e.target.checked,
                      tomaMedicamentos: !e.target.checked
                    }));
                  }}
                />
                No toma medicaciones
              </label>
            </div>

            {formData.tomaMedicamentos && (
              <>
                <div className="form-group">
                  <label>Medicamentos que toma:</label>
                  <textarea
                    value={formData.medicamentos}
                    onChange={(e) => handleInputChange('medicamentos', e.target.value)}
                    placeholder="Liste los medicamentos"
                    rows="3"
                    className="form-textarea"
                  />
                </div>

                <div className="form-group">
                  <label>Posología y Comentarios:</label>
                  <textarea
                    value={formData.posologia}
                    onChange={(e) => handleInputChange('posologia', e.target.value)}
                    placeholder="Detalle la posología y otros comentarios"
                    rows="3"
                    className="form-textarea"
                  />
                </div>

                <div className="checkbox-group">
                  <label className="checkbox-label">
                    <input
                      type="checkbox"
                      checked={formData.tomaBifosfonatos}
                      onChange={handleCheckboxChange('tomaBifosfonatos')}
                    />
                    Toma Bifosfonatos
                  </label>
                </div>
              </>
            )}

            {formData.tieneEnfermedades && (
              <div className="checkbox-group">
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.enTratamiento}
                    onChange={handleCheckboxChange('enTratamiento')}
                  />
                  Está en tratamiento
                </label>
              </div>
            )}

            <div className="form-group">
              <label htmlFor="hc-antecedentes-texto">Antecedentes (obligatorio):</label>
              <textarea
                id="hc-antecedentes-texto"
                required
                value={formData.antecedentesFamiliares}
                onChange={(e) => handleInputChange('antecedentesFamiliares', e.target.value)}
                placeholder="Antecedentes médicos, familiares, quirúrgicos, etc. Si no tiene, escriba &quot;Sin antecedentes&quot;"
                rows="3"
                className="form-textarea"
              />
            </div>
          </div>

          {/* Hábitos */}
          <div className="section" id="hc-higiene">
            <h3>Hábitos de Higiene</h3>
            <div className="form-row">
              <div className="form-group">
                <label>Cepillado dental (veces por día):</label>
                <input
                  type="number"
                  value={formData.cepilladoDental}
                  onChange={(e) => handleInputChange('cepilladoDental', e.target.value)}
                  min="0"
                  className="form-input"
                />
              </div>
              <div className="form-group">
                <label>Cepillado de encías (veces por día):</label>
                <input
                  type="number"
                  value={formData.cepilladoEncias}
                  onChange={(e) => handleInputChange('cepilladoEncias', e.target.value)}
                  min="0"
                  className="form-input"
                />
              </div>
              <div className="form-group">
                <label>Cepillado lingual (veces por día):</label>
                <input
                  type="number"
                  value={formData.cepilladoLingual}
                  onChange={(e) => handleInputChange('cepilladoLingual', e.target.value)}
                  min="0"
                  className="form-input"
                />
              </div>
            </div>
            
            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.usaHiloDental}
                  onChange={handleCheckboxChange('usaHiloDental')}
                />
                Usa Hilo dental
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.higieneProtesica}
                  onChange={handleCheckboxChange('higieneProtesica')}
                />
                Higiene protésica
              </label>
            </div>

            <div className="form-group">
              <label>Observaciones Higiénicas:</label>
              <textarea
                value={formData.observacionesHigienicas}
                onChange={(e) => handleInputChange('observacionesHigienicas', e.target.value)}
                placeholder="Campo para observaciones de higiene"
                rows="3"
                className="form-textarea"
              />
            </div>
          </div>

          {/* Hábitos y Consumo */}
          <div className="section" id="hc-consumo">
            <h3>Hábitos y Consumo</h3>
            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.fumador}
                  onChange={handleCheckboxChange('fumador')}
                />
                Fumador
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.consumeCafe}
                  onChange={handleCheckboxChange('consumeCafe')}
                />
                Consume café
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.consumeTe}
                  onChange={handleCheckboxChange('consumeTe')}
                />
                Consume té
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.consumeMate}
                  onChange={handleCheckboxChange('consumeMate')}
                />
                Consume mate
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.consumeAlcohol}
                  onChange={handleCheckboxChange('consumeAlcohol')}
                />
                Consume alcohol
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.consumeDrogas}
                  onChange={handleCheckboxChange('consumeDrogas')}
                />
                Consume drogas
              </label>
            </div>
          </div>

          {/* Apreciación General */}
          <div className="section" id="hc-apreciacion">
            <h3>Apreciación General</h3>
            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.apreciacionGeneral.lucido}
                  onChange={handleApreciacionGeneralChange('lucido')}
                />
                Lúcido
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.apreciacionGeneral.apiretico}
                  onChange={handleApreciacionGeneralChange('apiretico')}
                />
                Apirético
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.apreciacionGeneral.colaborador}
                  onChange={handleApreciacionGeneralChange('colaborador')}
                />
                Colaborador
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.apreciacionGeneral.ambulatorio}
                  onChange={handleApreciacionGeneralChange('ambulatorio')}
                />
                Ambulatorio
              </label>
            </div>
            <div className="form-group">
              <label>Detalle apreciación general:</label>
              <textarea
                value={formData.apreciacionGeneralDetalle}
                onChange={(e) => handleInputChange('apreciacionGeneralDetalle', e.target.value)}
                placeholder="Detalle apreciación general"
                rows="3"
                className="form-textarea"
              />
            </div>
          </div>

          {/* Examen Regional */}
          <div className="section" id="hc-regional">
            <h3>Examen Regional</h3>
            <div className="checkbox-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.facies}
                  onChange={handleExamenRegionalChange('facies')}
                />
                Facies
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.cuello}
                  onChange={handleExamenRegionalChange('cuello')}
                />
                Cuello
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.ganglios}
                  onChange={handleExamenRegionalChange('ganglios')}
                />
                Ganglios
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.atm}
                  onChange={handleExamenRegionalChange('atm')}
                />
                ATM
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.macizoFacial}
                  onChange={handleExamenRegionalChange('macizoFacial')}
                />
                Macizo facial
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.mandibula}
                  onChange={handleExamenRegionalChange('mandibula')}
                />
                Mandíbula
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.musculos}
                  onChange={handleExamenRegionalChange('musculos')}
                />
                Músculos
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.meso}
                  onChange={handleExamenRegionalChange('meso')}
                />
                Meso
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.dolico}
                  onChange={handleExamenRegionalChange('dolico')}
                />
                Dólico
              </label>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.examenRegional.braqui}
                  onChange={handleExamenRegionalChange('braqui')}
                />
                Braqui
              </label>
            </div>
            <div className="form-group">
              <label>Detalle examen regional:</label>
              <textarea
                value={formData.examenRegionalDetalle}
                onChange={(e) => handleInputChange('examenRegionalDetalle', e.target.value)}
                placeholder="Detalle examen regional"
                rows="3"
                className="form-textarea"
              />
            </div>
          </div>

          {/* Examen Local */}
          <div className="section" id="hc-local">
            <h3>Examen Local</h3>
            
            {/* Continente */}
            <div className="form-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.continenteAlteraciones}
                  onChange={(e) => setFormData(prev => ({ ...prev, continenteAlteraciones: e.target.checked }))}
                />
                Continente: ¿Existen alteraciones?
              </label>
            </div>

            {formData.continenteAlteraciones && (
              <div className="checkbox-group">
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.continenteOpciones.esfinterOralAnterior}
                    onChange={handleContinenteOpcionesChange('esfinterOralAnterior')}
                  />
                  Esfínter oral anterior
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.continenteOpciones.mejillas}
                    onChange={handleContinenteOpcionesChange('mejillas')}
                  />
                  Mejillas
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.continenteOpciones.paladar}
                    onChange={handleContinenteOpcionesChange('paladar')}
                  />
                  Paladar
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.continenteOpciones.pisoDeBoca}
                    onChange={handleContinenteOpcionesChange('pisoDeBoca')}
                  />
                  Piso de boca
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.continenteOpciones.esfinterOralPosterior}
                    onChange={handleContinenteOpcionesChange('esfinterOralPosterior')}
                  />
                  Esfínter oral posterior
                </label>
              </div>
            )}

            {/* Contenido */}
            <div className="form-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={formData.contenidoAlteraciones}
                  onChange={(e) => setFormData(prev => ({ ...prev, contenidoAlteraciones: e.target.checked }))}
                />
                Contenido: ¿Existen alteraciones?
              </label>
            </div>

            {formData.contenidoAlteraciones && (
              <div className="checkbox-group">
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.lenguaDorso}
                    onChange={handleContenidoOpcionesChange('lenguaDorso')}
                  />
                  Lengua dorso
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.lenguaVientre}
                    onChange={handleContenidoOpcionesChange('lenguaVientre')}
                  />
                  Lengua vientre
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.lenguaBordes}
                    onChange={handleContenidoOpcionesChange('lenguaBordes')}
                  />
                  Lengua bordes
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.lenguaFrenillo}
                    onChange={handleContenidoOpcionesChange('lenguaFrenillo')}
                  />
                  Lengua frenillo
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.saliva}
                    onChange={handleContenidoOpcionesChange('saliva')}
                  />
                  Saliva
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.rebordesResiduales}
                    onChange={handleContenidoOpcionesChange('rebordesResiduales')}
                  />
                  Rebordes residuales
                </label>
                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={formData.contenidoOpciones.bridasyFrenillos}
                    onChange={handleContenidoOpcionesChange('bridasyFrenillos')}
                  />
                  Bridas y frenillos
                </label>
              </div>
            )}
          </div>

          {/* Anexos: archivos del paciente (PDF, radiografías...). Se guardan al subirlos,
              no dependen del botón Guardar de la historia. */}
          <div className="section" id="hc-anexos">
            <h3>Anexos</h3>
            <AnexosHistoria paciente={pacienteSeleccionado} />
          </div>

          {/* Botones */}
          <div className="acciones-section">
            <div className="botones-container">
              <button 
                className="btn-guardar" 
                onClick={handleGuardar}
                disabled={loading || !pacienteSeleccionado || !consultaSel}
              >
                {loading ? 'Guardando...' : 'Guardar'}
              </button>
              

              
             <button 
                className="btn-volver" 
                onClick={() => window.history.back()}
              >
                Volver
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Modal Plan de Tratamiento */}
      {showPlanTratamiento && (
        <PlanTratamiento 
          paciente={pacienteSeleccionado}
          onClose={handleClosePlanTratamiento}
        />
      )}

      {/* Modal Diagnóstico y Pronóstico */}
      {showDiagnosticoPronostico && (
        <DiagnosticoPronostico 
          paciente={pacienteSeleccionado}
          onClose={handleCloseDiagnosticoPronostico}
        />
      )}
    </div>
  );
};

export default HistoriaClinica; 