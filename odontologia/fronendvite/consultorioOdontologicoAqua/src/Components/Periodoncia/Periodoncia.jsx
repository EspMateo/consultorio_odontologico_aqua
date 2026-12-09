import React, { useState, useEffect } from 'react';
import { useNavigate, useParams, useLocation } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import './Periodoncia.css';
import BotonIntroduccion from '../Introduccion/Introduccion';
import { PASOS_PERIODONCIA } from '../Introduccion/pasos';

const Periodoncia = () => {
  const navigate = useNavigate();
  const { pacienteId } = useParams();
  const location = useLocation();
  const pacienteFromState = location.state?.paciente;
  
  // Estados principales
  const [selectedPaciente, setSelectedPaciente] = useState(pacienteId || pacienteFromState?.id || '');
  const [pacientes, setPacientes] = useState([]);
  const [fechaRegistro, setFechaRegistro] = useState('');
  const [fechasDisponibles, setFechasDisponibles] = useState([]);
  const [fechaSeleccionada, setFechaSeleccionada] = useState('');
  const [tipoFicha, setTipoFicha] = useState('');
  const [dientesSeleccionados, setDientesSeleccionados] = useState({});
  const [indiceSarro, setIndiceSarro] = useState({});
  const [observaciones, setObservaciones] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState(null);
  const [periodonciaActual, setPeriodonciaActual] = useState(null);
  const [isModifying, setIsModifying] = useState(false);
  // Dientes marcados ausentes ("none") en el odontograma más reciente del paciente
  const [dientesAusentes, setDientesAusentes] = useState(new Set());

  // Números de dientes permanentes
  const dientesSuperiores = [18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28];
  const dientesInferiores = [48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38];
  const todosLosDientes = [...dientesSuperiores, ...dientesInferiores];

  // Establecer fecha actual por defecto
  useEffect(() => {
    const today = new Date().toISOString().split('T')[0];
    setFechaRegistro(today);
    cargarPacientes();
  }, []);

  // Cargar pacientes
  const cargarPacientes = async () => {
    try {
      const response = await axios.get(buildApiUrl('pacientes'));
      setPacientes(response.data);
    } catch (error) {
      setMessage('Error al cargar pacientes');
    }
  };

  // Cargar fechas disponibles cuando se selecciona un paciente
  useEffect(() => {
    if (selectedPaciente) {
      cargarFechasDisponibles();
    } else {
      setFechasDisponibles([]);
      setFechaSeleccionada('');
    }
  }, [selectedPaciente]);

  // El odontograma es la fuente de verdad de qué dientes están presentes
  // (igual que en Periodontograma): un diente con toothSelection "none"
  // no se puede marcar y no cuenta para los porcentajes.
  useEffect(() => {
    if (!selectedPaciente) {
      setDientesAusentes(new Set());
      return;
    }
    let cancelado = false;
    const cargarAusentes = async () => {
      try {
        const response = await axios.get(buildApiUrl(`odontogramas/paciente/${selectedPaciente}/reciente`));
        let chart = response.data?.datosDientes;
        if (typeof chart === 'string') chart = JSON.parse(chart);
        const ausentes = Object.entries(chart?.teeth || {})
          .filter(([, diente]) => diente?.toothSelection === 'none')
          .map(([numero]) => Number(numero));
        if (!cancelado) setDientesAusentes(new Set(ausentes));
      } catch {
        // Sin odontograma todavía: todos los dientes disponibles
        if (!cancelado) setDientesAusentes(new Set());
      }
    };
    cargarAusentes();
    return () => { cancelado = true; };
  }, [selectedPaciente]);

  const estaAusente = (numero) => dientesAusentes.has(numero);
  const dientesPresentes = todosLosDientes.filter(numero => !estaAusente(numero));

  // Cargar datos cuando se selecciona una fecha
  useEffect(() => {
    if (selectedPaciente && fechaSeleccionada) {
      cargarDatosPeriodoncia();
    }
  }, [fechaSeleccionada]);

  const cargarFechasDisponibles = async () => {
    try {
      const response = await axios.get(buildApiUrl(`periodoncia/paciente/${selectedPaciente}/fechas`));
      setFechasDisponibles(response.data);
      // Desde el historial de la historia clínica: abre el registro de esa fecha
      const fechaPedida = location.state?.fecha;
      if (fechaPedida && response.data.includes(fechaPedida)) setFechaSeleccionada(fechaPedida);
    } catch (error) {
      setFechasDisponibles([]);
    }
  };

  const cargarDatosPeriodoncia = async () => {
    try {
      setLoading(true);
      const response = await axios.get(buildApiUrl(`periodoncia/paciente/${selectedPaciente}/fecha/${fechaSeleccionada}`));
      const data = response.data;
      
      setTipoFicha(data.tipoFicha);
      setDientesSeleccionados(data.indicePlaca || {});
      setIndiceSarro(data.indiceSarro || {});
      setObservaciones(data.observaciones || '');
      setPeriodonciaActual(data);
      setIsModifying(true);
    } catch (error) {
      setMessage('Error al cargar datos de la fecha seleccionada');
      limpiarDatos();
    } finally {
      setLoading(false);
    }
  };

  const limpiarDatos = () => {
    setTipoFicha('');
    setDientesSeleccionados({});
    setIndiceSarro({});
    setObservaciones('');
    setPeriodonciaActual(null);
    setIsModifying(false);
  };

  const handlePacienteChange = (pacienteId) => {
    setSelectedPaciente(pacienteId);
    setFechaSeleccionada('');
    limpiarDatos();
  };

  const handleFechaChange = (fecha) => {
    setFechaSeleccionada(fecha);
    if (fecha === '') {
      limpiarDatos();
    }
  };

  const handleTipoFichaChange = (tipo) => {
    setTipoFicha(tipo);
  };

  const handleDienteClick = (numeroDiente, sector) => {
    if (estaAusente(numeroDiente)) return;
    const key = `${numeroDiente}-${sector}`;
    setDientesSeleccionados(prev => ({
      ...prev,
      [key]: !prev[key]
    }));
  };

  const getDienteClass = (numeroDiente, sector) => {
    const key = `${numeroDiente}-${sector}`;
    return dientesSeleccionados[key] ? 'selected' : '';
  };

  const handleSarroClick = (numeroDiente, sector) => {
    if (estaAusente(numeroDiente)) return;
    setIndiceSarro(prev => ({
      ...prev,
      [numeroDiente]: {
        ...prev[numeroDiente],
        [sector]: !prev[numeroDiente]?.[sector]
      }
    }));
  };

  const getSarroClass = (numeroDiente, sector) => {
    return indiceSarro[numeroDiente]?.[sector] ? 'selected' : '';
  };

  const calcularPorcentajePlaca = () => {
    // Solo cuentan los dientes presentes según el odontograma
    const sectoresConPlaca = Object.entries(dientesSeleccionados)
      .filter(([key, marcado]) => marcado && !estaAusente(Number(key.split('-')[0])))
      .length;

    // Dientes presentes × 4 caras
    const totalSectoresPosibles = dientesPresentes.length * 4;
    
    return totalSectoresPosibles > 0 ? Math.round((sectoresConPlaca / totalSectoresPosibles) * 100) : 0;
  };

  const calcularPorcentajeSarro = () => {
    let sectoresConSarro = 0;
    
    // Contar solo los sectores que realmente tienen sarro
    dientesPresentes.forEach(numero => {
      const dienteSarro = indiceSarro[numero];
      if (dienteSarro) {
        Object.values(dienteSarro).forEach(tieneSarro => {
          if (tieneSarro) sectoresConSarro++;
        });
      }
    });
    
    // Dientes presentes × 2 sectores (superior e inferior)
    const totalSectoresPosibles = dientesPresentes.length * 2;
    
    return totalSectoresPosibles > 0 ? Math.round((sectoresConSarro / totalSectoresPosibles) * 100) : 0;
  };

  const handleGuardar = async () => {
    if (!selectedPaciente || !tipoFicha) {
      setMessage('Por favor complete todos los campos requeridos');
      return;
    }

    setLoading(true);
    try {
      const periodonciaData = {
        pacienteId: parseInt(selectedPaciente),
        fechaRegistro: fechaRegistro,
        tipoFicha: tipoFicha,
        indicePlaca: dientesSeleccionados,
        indiceSarro: indiceSarro,
        observaciones: observaciones
      };

      await axios.post(buildApiUrl('periodoncia'), periodonciaData);
      
      setMessage(null);
      
      // Recargar fechas disponibles
      await cargarFechasDisponibles();
      
      // Limpiar los datos después de guardar exitosamente
      limpiarDatos();
      
    } catch (error) {
      setMessage('Error al guardar: ' + (error.response?.data?.error || error.message));
    } finally {
      setLoading(false);
    }
  };

  const handleModificar = async () => {
    if (!periodonciaActual) {
      setMessage('No hay datos para modificar');
      return;
    }

    setLoading(true);
    try {
      const periodonciaData = {
        pacienteId: parseInt(selectedPaciente),
        fechaRegistro: fechaRegistro,
        tipoFicha: tipoFicha,
        indicePlaca: dientesSeleccionados,
        indiceSarro: indiceSarro,
        observaciones: observaciones
      };

      await axios.put(buildApiUrl(`periodoncia/${periodonciaActual.id}`), periodonciaData);
      
      setMessage(null);
      
      // Recargar fechas disponibles después de modificar
      await cargarFechasDisponibles();
      
    } catch (error) {
      setMessage('Error al modificar: ' + (error.response?.data?.error || error.message));
    } finally {
      setLoading(false);
    }
  };

  const handlePeriodontograma = () => {
    if (selectedPaciente) {
      navigate(`/dashboard/pacientes/periodontograma/${selectedPaciente}`, { 
        state: { paciente: pacientes.find(p => p.id == selectedPaciente) } 
      });
    }
  };


  // Cuadrado dividido por las diagonales en 4 triángulos.
  // Se conservan las claves de sector ya guardadas en la BD para no perder registros previos.
  const caras = [
    { sector: 'superior-izquierdo', nombre: 'superior',  puntos: '0,0 40,0 20,20' },
    { sector: 'superior-derecho',   nombre: 'derecha',   puntos: '40,0 40,40 20,20' },
    { sector: 'inferior-derecho',   nombre: 'inferior',  puntos: '40,40 0,40 20,20' },
    { sector: 'inferior-izquierdo', nombre: 'izquierda', puntos: '0,40 0,0 20,20' },
  ];

  const renderDienteCubo = (numero) => {
    const ausente = estaAusente(numero);
    return (
    <div
      key={numero}
      className={`diente-cubo ${ausente ? 'ausente' : ''}`}
      title={ausente ? `Diente ${numero} ausente (según odontograma)` : undefined}
    >
      <svg className="diente-cubo-svg" viewBox="0 0 40 40">
        {caras.map(({ sector, nombre, puntos }) => (
          <polygon
            key={sector}
            points={puntos}
            className={`cubo-cara ${ausente ? '' : getDienteClass(numero, sector)}`}
            role="button"
            tabIndex={ausente ? -1 : 0}
            aria-disabled={ausente}
            aria-label={`Diente ${numero}, cara ${nombre}`}
            aria-pressed={!!dientesSeleccionados[`${numero}-${sector}`]}
            onClick={() => handleDienteClick(numero, sector)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                handleDienteClick(numero, sector);
              }
            }}
          />
        ))}
        <rect className="diente-cubo-borde" x="0.75" y="0.75" width="38.5" height="38.5" />
      </svg>
      <div className="diente-numero-placa">{numero}</div>
    </div>
    );
  };

  const renderDienteSarro = (numero) => {
    const ausente = estaAusente(numero);
    return (
    <div
      key={numero}
      className={`diente-sarro-cubo ${ausente ? 'ausente' : ''}`}
      title={ausente ? `Diente ${numero} ausente (según odontograma)` : undefined}
    >
      <div className="diente-sarro-grid">
        <button 
          className={`sarro-cara sarro-superior ${ausente ? '' : getSarroClass(numero, 'superior')}`}
          onClick={() => handleSarroClick(numero, 'superior')}
          disabled={ausente}
        ></button>
        <button 
          className={`sarro-cara sarro-inferior ${ausente ? '' : getSarroClass(numero, 'inferior')}`}
          onClick={() => handleSarroClick(numero, 'inferior')}
          disabled={ausente}
        ></button>
      </div>
      <div className="diente-numero">{numero}</div>
    </div>
    );
  };

  const pacienteActual = pacienteFromState || pacientes.find(p => p.id == selectedPaciente);
  const nombrePaciente = pacienteActual ? ` — ${pacienteActual.name} ${pacienteActual.lastname}` : '';

  return (
    <div className="periodoncia-container">
      <div className="periodoncia-header">
        <div className="titulo-con-intro">
          <h1>Periodoncia{nombrePaciente}</h1>
          <BotonIntroduccion pasos={PASOS_PERIODONCIA} />
        </div>
      </div>
      
      <div className="periodoncia-content">
        <div className="form-section">
          {/* Selección de paciente y fecha */}
          <div className="form-row">
            <div className="form-group">
              <label>Paciente:</label>
              <select 
                value={selectedPaciente} 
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
            
            <div className="form-group">
              <label>Fecha de Registro:</label>
              <input
                type="date"
                value={fechaRegistro}
                onChange={(e) => setFechaRegistro(e.target.value)}
                className="form-input"
              />
            </div>

            <div className="form-group">
              <label>Fechas Disponibles:</label>
              <select 
                value={fechaSeleccionada} 
                onChange={(e) => handleFechaChange(e.target.value)}
                className="form-select"
              >
                <option value="">Seleccionar fecha</option>
                {fechasDisponibles.map(fecha => (
                  <option key={fecha} value={fecha}>
                    {String(fecha).split('-').reverse().join('/')}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Tipo de Ficha - Compacto */}
          <div className="tipo-ficha-section">
            <h3>Tipo de Ficha:</h3>
            <div className="tipo-ficha-options">
              <label className="tipo-ficha-option">
                <input
                  type="radio"
                  name="tipoFicha"
                  value="INICIAL"
                  checked={tipoFicha === 'INICIAL'}
                  onChange={() => handleTipoFichaChange('INICIAL')}
                  className="radio-input"
                />
                <span className="radio-custom"></span>
                <span className="option-text">INICIAL</span>
              </label>

              <label className="tipo-ficha-option">
                <input
                  type="radio"
                  name="tipoFicha"
                  value="REEVALUACION"
                  checked={tipoFicha === 'REEVALUACION'}
                  onChange={() => handleTipoFichaChange('REEVALUACION')}
                  className="radio-input"
                />
                <span className="radio-custom"></span>
                <span className="option-text">REEVALUACIÓN</span>
              </label>

              <label className="tipo-ficha-option">
                <input
                  type="radio"
                  name="tipoFicha"
                  value="CONTROL_PERIODICO"
                  checked={tipoFicha === 'CONTROL_PERIODICO'}
                  onChange={() => handleTipoFichaChange('CONTROL_PERIODICO')}
                  className="radio-input"
                />
                <span className="radio-custom"></span>
                <span className="option-text">CONTROL PERIÓDICO</span>
              </label>
            </div>
          </div>

          {/* Índice de Placa */}
          <div className="indice-placa-section">
            <h3>Índice de Placa</h3>
            {dientesAusentes.size > 0 && (
              <p className="dientes-ausentes-nota">
                Dientes ausentes según el odontograma: {[...dientesAusentes].sort((a, b) => a - b).join(', ')}.
                No se pueden marcar y no cuentan en los porcentajes.
              </p>
            )}
            <div className="odontograma-permanente">
              <div className="fila-dientes-superior">
                {dientesSuperiores.map(numero => renderDienteCubo(numero))}
              </div>
              <div className="fila-dientes-inferior">
                {dientesInferiores.map(numero => renderDienteCubo(numero))}
              </div>
            </div>
            
            <div className="indice-placa-info">
              <div className="porcentaje-item">
                <span className="porcentaje-label">Índice de placa:</span>
                <span className="porcentaje-valor">{calcularPorcentajePlaca()}%</span>
              </div>
            </div>
          </div>

          {/* Índice de Sarro */}
          <div className="indice-sarro-section">
            <h3>Índice de Sarro</h3>
            <div className="odontograma-sarro">
              <div className="fila-dientes-superior">
                {dientesSuperiores.map(numero => renderDienteSarro(numero))}
              </div>
              <div className="fila-dientes-inferior">
                {dientesInferiores.map(numero => renderDienteSarro(numero))}
              </div>
            </div>
            
            <div className="indice-sarro-info">
              <div className="porcentaje-item">
                <span className="porcentaje-label">Índice de sarro:</span>
                <span className="porcentaje-valor">{calcularPorcentajeSarro()}%</span>
              </div>
            </div>
          </div>

          {/* Observaciones */}
          <div className="observaciones-section">
            <h3>Observaciones</h3>
            <textarea
              value={observaciones}
              onChange={(e) => setObservaciones(e.target.value)}
              placeholder="Agregar observaciones..."
              rows="3"
              className="observaciones-textarea"
            />
          </div>

          {/* Mensajes y Botones */}
          <div className="acciones-section">
            {message && (
              <div className={`message ${message.includes('Error') ? 'error' : 'success'}`}>
                {message}
              </div>
            )}
            
            <div className="botones-container">
              <button 
                className="btn-nuevo-guardar"
                onClick={handleGuardar}
                disabled={loading || !selectedPaciente || !tipoFicha}
              >
                {loading ? 'Guardando...' : 'Guardar'}
              </button>
              
              {isModifying && (
                <button 
                  className="btn-modificar" 
                  onClick={handleModificar}
                  disabled={loading}
                >
                  {loading ? 'Modificando...' : 'Modificar'}
                </button>
              )}

              <button 
                className="btn-periodontograma" 
                onClick={handlePeriodontograma}
                disabled={loading || !selectedPaciente}
              >
                Periodontograma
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
    </div>
  );
};

export default Periodoncia; 