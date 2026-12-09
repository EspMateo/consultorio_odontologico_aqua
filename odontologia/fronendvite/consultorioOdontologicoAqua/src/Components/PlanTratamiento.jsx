import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { buildApiUrl } from '../config';
import './styles/PlanTratamiento.css';

// Tipos de tratamiento clickeables; "Otro" habilita escribir el nombre
const TIPOS_TRATAMIENTO = ['Endodoncia', 'Ortodoncia', 'Periodoncia', 'Prótesis', 'Urgencia', 'Implante'];

const TipoTratamiento = ({ valor, onCambiar }) => {
  // Si el tratamiento guardado no es de la lista, es "Otro" con su nombre escrito
  const [otro, setOtro] = useState(Boolean(valor) && !TIPOS_TRATAMIENTO.includes(valor));

  return (
    <div className="tipo-tratamiento">
      <div className="tipo-tratamiento-opciones" role="radiogroup" aria-label="Tipo de tratamiento">
        {TIPOS_TRATAMIENTO.map((tipo) => (
          <button
            key={tipo}
            type="button"
            role="radio"
            aria-checked={!otro && valor === tipo}
            className={`tipo-tratamiento-opcion${!otro && valor === tipo ? ' seleccionada' : ''}`}
            onClick={() => { setOtro(false); onCambiar(tipo); }}
          >
            {tipo}
          </button>
        ))}
        <button
          type="button"
          role="radio"
          aria-checked={otro}
          className={`tipo-tratamiento-opcion${otro ? ' seleccionada' : ''}`}
          onClick={() => { if (!otro) { setOtro(true); onCambiar(''); } }}
        >
          Otro
        </button>
      </div>
      {otro && (
        <input
          type="text"
          value={valor}
          onChange={(e) => onCambiar(e.target.value)}
          placeholder="Nombre del tratamiento"
          className="form-input"
          maxLength={100}
          autoFocus
        />
      )}
    </div>
  );
};

// Selección de varios tipos a la vez para el plan; "Otro" habilita escribir un nombre
const TiposTratamientoMultiples = ({ tipos, otro, otroNombre, onCambiar }) => {
  const alternarTipo = (tipo) => {
    onCambiar((prev) => ({
      tipos: prev.tipos.includes(tipo) ? prev.tipos.filter((t) => t !== tipo) : [...prev.tipos, tipo]
    }));
  };

  return (
    <div className="tipo-tratamiento">
      <div className="tipo-tratamiento-opciones" role="group" aria-label="Tratamientos">
        {TIPOS_TRATAMIENTO.map((tipo) => (
          <button
            key={tipo}
            type="button"
            aria-pressed={tipos.includes(tipo)}
            className={`tipo-tratamiento-opcion${tipos.includes(tipo) ? ' seleccionada' : ''}`}
            onClick={() => alternarTipo(tipo)}
          >
            {tipo}
          </button>
        ))}
        <button
          type="button"
          aria-pressed={otro}
          className={`tipo-tratamiento-opcion${otro ? ' seleccionada' : ''}`}
          onClick={() => onCambiar({ otro: !otro })}
        >
          Otro
        </button>
      </div>
      {otro && (
        <input
          type="text"
          value={otroNombre}
          onChange={(e) => onCambiar({ otroNombre: e.target.value })}
          placeholder="Nombre del tratamiento"
          className="form-input"
          maxLength={100}
          autoFocus
        />
      )}
    </div>
  );
};

const PLAN_VACIO = {
  tipos: [],
  otro: false,
  otroNombre: '',
  descripcion: '',
  duracion: '',
  seguimiento: '',
  fechaInicio: '',
  fechaFin: ''
};

const PlanTratamiento = ({ paciente, onClose }) => {
  // Formulario del plan (siempre visible): varios tratamientos con datos en común
  const [plan, setPlan] = useState(PLAN_VACIO);
  const [showEditarTratamiento, setShowEditarTratamiento] = useState(false);
  const [showDetallesTratamiento, setShowDetallesTratamiento] = useState(false);
  const [tratamientoSeleccionado, setTratamientoSeleccionado] = useState(null);
  const [tratamientos, setTratamientos] = useState([]);
  const [tratamientoActual, setTratamientoActual] = useState(null);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState(null);
  const [messageType, setMessageType] = useState('info');
  const [showMessageModal, setShowMessageModal] = useState(false);

  // Estado para el formulario de nuevo tratamiento
  const [nuevoTratamiento, setNuevoTratamiento] = useState({
    nombre: '',
    descripcion: '',
    fechaInicio: '',
    fechaFin: '',
    seguimiento: '',
    duracion: ''
  });

  // Función para mostrar mensajes como modal
  const showMessage = (msg, type = 'info', duration = 3000) => {
    setMessage(msg);
    setMessageType(type);
    setShowMessageModal(true);
    
    if (duration > 0) {
      setTimeout(() => {
        setShowMessageModal(false);
        setMessage(null);
        setMessageType('info');
      }, duration);
    }
  };

  // Función para cerrar mensaje manualmente
  const closeMessage = () => {
    setShowMessageModal(false);
    setMessage(null);
    setMessageType('info');
  };

  // Cargar tratamientos del paciente
  useEffect(() => {
    if (paciente?.id) {
      cargarTratamientos();
    }
  }, [paciente]);

  const cargarTratamientos = async () => {
    try {
      setLoading(true);
      const response = await axios.get(buildApiUrl(`tratamientos/paciente/${paciente.id}`));
      
      // El backend devuelve { tratamientos: [...], total: ... }
      const tratamientosData = response.data.tratamientos || response.data;
      setTratamientos(tratamientosData);
      
      // Buscar tratamientos activos
      if (tratamientosData && tratamientosData.length > 0) {
        const activos = tratamientosData.filter(t => t.activo);
        if (activos.length > 0) {
          setTratamientoActual(activos[0]); // Mostrar el primero como principal
        } else {
          setTratamientoActual(null);
        }
      } else {
        setTratamientoActual(null);
      }
    } catch (error) {
      showMessage('Error al cargar tratamientos', 'error');
      setTratamientos([]);
      setTratamientoActual(null);
    } finally {
      setLoading(false);
    }
  };

  const handleEditarTratamiento = (tratamiento) => {
    if (tratamiento) {
      setTratamientoActual(tratamiento);
      setNuevoTratamiento({
        nombre: tratamiento.nombre || '',
        descripcion: tratamiento.descripcion || '',
        fechaInicio: tratamiento.fechaInicio || '',
        fechaFin: tratamiento.fechaFin || '',
        seguimiento: tratamiento.seguimiento || '',
        duracion: tratamiento.duracion || ''
      });
      setShowEditarTratamiento(true);
    }
  };

  const handleInputChange = (field, value) => {
    setNuevoTratamiento(prev => ({
      ...prev,
      [field]: value
    }));
  };

  // Acepta un objeto o una función del estado anterior
  const cambiarPlan = (cambios) => setPlan((prev) => ({
    ...prev,
    ...(typeof cambios === 'function' ? cambios(prev) : cambios)
  }));

  // Crea un tratamiento por cada tipo elegido, todos con la misma descripción y datos
  const handleGuardarPlan = async () => {
    const nombres = [...plan.tipos];
    if (plan.otro && plan.otroNombre.trim()) nombres.push(plan.otroNombre.trim());
    if (!nombres.length) {
      showMessage('Elegí al menos un tratamiento', 'error');
      return;
    }
    if (plan.otro && !plan.otroNombre.trim()) {
      showMessage('Escribí el nombre del tratamiento en "Otro"', 'error');
      return;
    }
    if (!plan.descripcion.trim()) {
      showMessage('Completá la descripción', 'error');
      return;
    }

    setLoading(true);
    const fallidos = [];
    for (const nombre of nombres) {
      try {
        await axios.post(buildApiUrl('tratamientos'), {
          nombre,
          descripcion: plan.descripcion.trim(),
          duracion: plan.duracion,
          seguimiento: plan.seguimiento,
          fechaInicio: plan.fechaInicio,
          fechaFin: plan.fechaFin,
          pacienteId: paciente.id,
          activo: true
        });
      } catch (error) {
        fallidos.push(`${nombre}: ${error.response?.data?.error || 'no se pudo guardar'}`);
      }
    }
    await cargarTratamientos();
    setLoading(false);
    if (fallidos.length) {
      showMessage(fallidos.join(' · '), 'error', 0);
    } else {
      setMessage(null);
      setPlan(PLAN_VACIO);
    }
  };

  const handleActualizarTratamiento = async () => {
    if (!nuevoTratamiento.nombre || !nuevoTratamiento.descripcion) {
      showMessage('Por favor complete los campos obligatorios', 'error');
      return;
    }

    try {
      setLoading(true);
      const tratamientoData = {
        ...nuevoTratamiento,
        pacienteId: paciente.id,
        activo: true
      };

      const response = await axios.put(buildApiUrl(`tratamientos/${tratamientoActual.id}`), tratamientoData);
      
      setMessage(null);
      setShowEditarTratamiento(false);
      
      // Recargar tratamientos
      await cargarTratamientos();
      
    } catch (error) {
      const errorMsg = error.response?.data?.error || error.message || 'Error al actualizar tratamiento';
      showMessage(errorMsg, 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleCompletarTratamiento = async (tratamiento) => {
    if (!tratamiento) return;

    try {
      setLoading(true);
      const response = await axios.put(buildApiUrl(`tratamientos/${tratamiento.id}/desactivar`));
      
      setMessage(null);
      
      // Recargar tratamientos
      await cargarTratamientos();
      
    } catch (error) {
      const errorMsg = error.response?.data?.error || error.message || 'Error al completar tratamiento';
      showMessage(errorMsg, 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleCancelar = () => {
    setShowEditarTratamiento(false);
    setShowDetallesTratamiento(false);
    setTratamientoSeleccionado(null);
    setNuevoTratamiento({
      nombre: '',
      descripcion: '',
      fechaInicio: '',
      fechaFin: '',
      seguimiento: '',
      duracion: ''
    });
  };

  const handleVerDetallesTratamiento = (tratamiento) => {
    setTratamientoSeleccionado(tratamiento);
    setShowDetallesTratamiento(true);
  };

  const formatDate = (dateString) => {
    if (!dateString) return '';
    return new Date(dateString).toLocaleDateString('es-ES');
  };

  return (
    <div className="plan-tratamiento-overlay">
      <div className="plan-tratamiento-modal">
        <div className="plan-tratamiento-header">
          <h2>Plan de Tratamiento{paciente ? ` — ${paciente.name} ${paciente.lastname}` : ''}</h2>
          <button className="btn-cerrar" onClick={onClose}>
            ×
          </button>
        </div>

        <div className="plan-tratamiento-content">
          {loading && (
            <div className="loading-overlay">
              <div className="loading-spinner"></div>
              <p>Cargando...</p>
            </div>
          )}

          {/* Nuevo plan: se eligen uno o varios tratamientos directamente */}
          <div className="plan-nuevo-section">
            <h3>Nuevo tratamiento</h3>
            <div className="form-section">
              <div className="form-group">
                <label>Tratamientos *</label>
                <TiposTratamientoMultiples
                  tipos={plan.tipos}
                  otro={plan.otro}
                  otroNombre={plan.otroNombre}
                  onCambiar={cambiarPlan}
                />
              </div>

              <div className="form-group">
                <label>Descripción *</label>
                <textarea
                  value={plan.descripcion}
                  onChange={(e) => cambiarPlan({ descripcion: e.target.value })}
                  placeholder="Describa el tratamiento a realizar"
                  rows="3"
                  className="form-textarea"
                />
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label>Duración</label>
                  <input
                    type="text"
                    value={plan.duracion}
                    onChange={(e) => cambiarPlan({ duracion: e.target.value })}
                    placeholder="Ej: 6 meses, 1 año, etc."
                    className="form-input"
                  />
                </div>
                <div className="form-group">
                  <label>Seguimiento</label>
                  <input
                    type="text"
                    value={plan.seguimiento}
                    onChange={(e) => cambiarPlan({ seguimiento: e.target.value })}
                    placeholder="Ej: Mensual, Semanal, etc."
                    className="form-input"
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label>Fecha de Inicio</label>
                  <input
                    type="date"
                    value={plan.fechaInicio}
                    onChange={(e) => cambiarPlan({ fechaInicio: e.target.value })}
                    className="form-input"
                  />
                </div>
                <div className="form-group">
                  <label>Fecha de Fin</label>
                  <input
                    type="date"
                    value={plan.fechaFin}
                    onChange={(e) => cambiarPlan({ fechaFin: e.target.value })}
                    className="form-input"
                  />
                </div>
              </div>

              <div className="form-actions">
                <button className="btn-guardar" onClick={handleGuardarPlan} disabled={loading}>
                  {loading ? 'Guardando...' : 'Guardar'}
                </button>
              </div>
            </div>
          </div>

          {/* Panel de Tratamientos Activos */}
          <div className="tratamiento-actual-section">
            <h3>Tratamientos Activos</h3>
            {tratamientos.filter(t => t.activo).length > 0 ? (
              <div className="tratamientos-activos-lista">
                {tratamientos.filter(t => t.activo).map((tratamiento, index) => (
                  <div key={tratamiento.id} className="tratamiento-actual-card">
                    <div className="tratamiento-header">
                      <h4>{tratamiento.nombre}</h4>
                      <div className="tratamiento-header-actions">
                        <span className="estado activo">
                          Activo
                        </span>
                        <button 
                          className="btn-editar-tratamiento"
                          onClick={() => handleEditarTratamiento(tratamiento)}
                          disabled={loading}
                        >
                          Editar
                        </button>
                        <button
                          className="btn-completar-tratamiento"
                          onClick={() => handleCompletarTratamiento(tratamiento)}
                          disabled={loading}
                        >
                          Completar
                        </button>
                      </div>
                    </div>
                    <div className="tratamiento-details">
                      <p><strong>Descripción:</strong> {tratamiento.descripcion}</p>
                      <p><strong>Duración:</strong> {tratamiento.duracion}</p>
                      <p><strong>Fecha de inicio:</strong> {formatDate(tratamiento.fechaInicio)}</p>
                      <p><strong>Fecha de fin:</strong> {formatDate(tratamiento.fechaFin)}</p>
                      {tratamiento.seguimiento && (
                        <p><strong>Seguimiento:</strong> {tratamiento.seguimiento}</p>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="no-tratamiento">
                <p>No hay tratamientos activos para este paciente.</p>
              </div>
            )}
          </div>

          {/* Lista de tratamientos anteriores */}
          {tratamientos.length > 1 && (
            <div className="tratamientos-anteriores-section">
              <h3>Tratamientos Anteriores</h3>
              <div className="tratamientos-lista">
                {tratamientos
                  .filter(t => t.id !== tratamientoActual?.id)
                  .map(tratamiento => (
                    <div 
                      key={tratamiento.id} 
                      className="tratamiento-item"
                      onClick={() => handleVerDetallesTratamiento(tratamiento)}
                      style={{ cursor: 'pointer' }}
                    >
                      <div className="tratamiento-item-header">
                        <h4>{tratamiento.nombre}</h4>
                        <span className={`estado ${tratamiento.activo ? 'activo' : 'inactivo'}`}>
                          {tratamiento.activo ? 'Activo' : 'Completado'}
                        </span>
                      </div>
                      <p><strong>Descripción:</strong> {tratamiento.descripcion}</p>
                      <p><strong>Duración:</strong> {tratamiento.duracion}</p>
                      <p><strong>Período:</strong> {formatDate(tratamiento.fechaInicio)} - {formatDate(tratamiento.fechaFin)}</p>
                      <div className="tratamiento-item-hint">
                        <small>Haz clic para ver detalles completos</small>
                      </div>
                    </div>
                  ))}
              </div>
            </div>
          )}

          {/* Modal para editar tratamiento */}
          {showEditarTratamiento && (
            <div className="nuevo-tratamiento-modal">
              <div className="nuevo-tratamiento-content">
                <div className="nuevo-tratamiento-header">
                  <h3>Editar Tratamiento</h3>
                  <button className="btn-cerrar" onClick={handleCancelar}>
                    ×
                  </button>
                </div>

                <div className="form-section">
                  <div className="form-group">
                    <label>Tipo de tratamiento *</label>
                    <TipoTratamiento
                      valor={nuevoTratamiento.nombre}
                      onCambiar={(v) => handleInputChange('nombre', v)}
                    />
                  </div>

                  <div className="form-group">
                    <label>Descripción *</label>
                    <textarea
                      value={nuevoTratamiento.descripcion}
                      onChange={(e) => handleInputChange('descripcion', e.target.value)}
                      placeholder="Describa el tratamiento a realizar"
                      rows="4"
                      className="form-textarea"
                    />
                  </div>

                  <div className="form-row">
                    <div className="form-group">
                      <label>Duración</label>
                      <input
                        type="text"
                        value={nuevoTratamiento.duracion}
                        onChange={(e) => handleInputChange('duracion', e.target.value)}
                        placeholder="Ej: 6 meses, 1 año, etc."
                        className="form-input"
                      />
                    </div>
                    <div className="form-group">
                      <label>Seguimiento</label>
                      <input
                        type="text"
                        value={nuevoTratamiento.seguimiento}
                        onChange={(e) => handleInputChange('seguimiento', e.target.value)}
                        placeholder="Ej: Mensual, Semanal, etc."
                        className="form-input"
                      />
                    </div>
                  </div>

                  <div className="form-row">
                    <div className="form-group">
                      <label>Fecha de Inicio</label>
                      <input
                        type="date"
                        value={nuevoTratamiento.fechaInicio}
                        onChange={(e) => handleInputChange('fechaInicio', e.target.value)}
                        className="form-input"
                      />
                    </div>
                    <div className="form-group">
                      <label>Fecha de Fin</label>
                      <input
                        type="date"
                        value={nuevoTratamiento.fechaFin}
                        onChange={(e) => handleInputChange('fechaFin', e.target.value)}
                        className="form-input"
                      />
                    </div>
                  </div>

                  <div className="form-actions">
                    <button 
                      className="btn-guardar"
                      onClick={handleActualizarTratamiento}
                      disabled={loading}
                    >
                      {loading ? 'Actualizando...' : 'Actualizar Tratamiento'}
                    </button>
                    <button 
                      className="btn-cancelar"
                      onClick={handleCancelar}
                      disabled={loading}
                    >
                      Cancelar
                    </button>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Modal para ver detalles del tratamiento */}
          {showDetallesTratamiento && tratamientoSeleccionado && (
            <div className="nuevo-tratamiento-modal">
              <div className="nuevo-tratamiento-content">
                <div className="nuevo-tratamiento-header">
                  <h3>Detalles del Tratamiento</h3>
                  <button className="btn-cerrar" onClick={handleCancelar}>
                    ×
                  </button>
                </div>

                <div className="form-section">
                  <div className="detalles-tratamiento-content">
                    <div className="detalle-item">
                      <h4>Información General</h4>
                      <div className="detalle-info">
                        <p><strong>Tratamiento:</strong> {tratamientoSeleccionado.nombre}</p>
                        <p><strong>Estado:</strong> 
                          <span className={`estado ${tratamientoSeleccionado.activo ? 'activo' : 'inactivo'}`}>
                            {tratamientoSeleccionado.activo ? 'Activo' : 'Completado'}
                          </span>
                        </p>
                      </div>
                    </div>

                    <div className="detalle-item">
                      <h4>Descripción</h4>
                      <div className="detalle-info">
                        <p>{tratamientoSeleccionado.descripcion}</p>
                      </div>
                    </div>

                    <div className="detalle-item">
                      <h4>Duración y Seguimiento</h4>
                      <div className="detalle-info">
                        <p><strong>Duración:</strong> {tratamientoSeleccionado.duracion || 'No especificada'}</p>
                        <p><strong>Seguimiento:</strong> {tratamientoSeleccionado.seguimiento || 'No especificado'}</p>
                      </div>
                    </div>

                    <div className="detalle-item">
                      <h4>Fechas del Tratamiento</h4>
                      <div className="detalle-info">
                        <p><strong>Fecha de Inicio:</strong> {formatDate(tratamientoSeleccionado.fechaInicio) || 'No especificada'}</p>
                        <p><strong>Fecha de Fin:</strong> {formatDate(tratamientoSeleccionado.fechaFin) || 'No especificada'}</p>
                      </div>
                    </div>

                    {tratamientoSeleccionado.createdAt && (
                      <div className="detalle-item">
                        <h4>Información del Sistema</h4>
                        <div className="detalle-info">
                          <p><strong>Fecha de Creación:</strong> {formatDate(tratamientoSeleccionado.createdAt)}</p>
                          {tratamientoSeleccionado.updatedAt && (
                            <p><strong>Última Actualización:</strong> {formatDate(tratamientoSeleccionado.updatedAt)}</p>
                          )}
                        </div>
                      </div>
                    )}
                  </div>

                  <div className="form-actions">
                    <button 
                      className="btn-cancelar"
                      onClick={handleCancelar}
                    >
                      Cerrar
                    </button>
                  </div>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Modal de mensaje */}
        {showMessageModal && message && (
          <div className="message-modal-overlay">
            <div className={`message-modal ${messageType}`}>
              <div className="message-modal-content">
                <div className="message-modal-header">
                  <h3>
                    {messageType === 'success' ? 'Éxito' :
                     messageType === 'error' ? 'Error' :
                     'Información'}
                  </h3>
                  <button className="btn-cerrar" onClick={closeMessage}>
                    ×
                  </button>
                </div>
                <div className="message-modal-body">
                  <p>{message}</p>
                </div>
                <div className="message-modal-actions">
                  <button 
                    className="btn-aceptar"
                    onClick={closeMessage}
                  >
                    Aceptar
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default PlanTratamiento; 