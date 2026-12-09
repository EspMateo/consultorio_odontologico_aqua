import React from 'react';
import FullCalendar from '@fullcalendar/react';
import dayGridPlugin from '@fullcalendar/daygrid';
import useEsMovil from '../../hooks/useEsMovil';
import '../PatientRegistration.css';
import '../styles/TablaPacientes.css';
import '../ControlFinanciero/ControlFinanciero.css';
import '../Horarios/HorariosAtencion.css';
import '../Perfil/Perfil.css';
import '../Admin/Admin.css';
import '../Introduccion/Introduccion.css';
import '../styles/HistoriaClinica.css';
import '../styles/EditarPaciente.css';
import '../Odontograma/Odontograma.css';
import '../Presupuesto/Presupuesto.css';
import '../Periodoncia/Periodoncia.css';
import '../Endodoncia/Endodoncia.css';
import '../Anexos/AnexosHistoria.css';
import '../Ortodoncia/Ortodoncia.css';
import './Skeleton.css';

/*
 * Skeletons de cada pestaña. Repiten el mismo marcado y las mismas clases que la
 * vista real (así heredan sus medidas y sus media queries) y reemplazan el
 * contenido por bloques con brillo.
 */

// Texto real con el brillo encima: ocupa exactamente lo que ocuparía la palabra
const Sk = ({ children }) => <span className="sk">{children}</span>;

// Línea de un largo dado, para valores que todavía no se conocen
const Linea = ({ ancho = '70%' }) => <span className="sk sk-linea" style={{ width: ancho }} />;

const Boton = ({ className = '', children }) => (
  <button type="button" className={`${className} sk`} tabIndex={-1}>{children}</button>
);

// Lugar del botón de introducción
const Intro = () => <span className="intro-boton sk" />;

const Campo = ({ className = '', type = 'text' }) => (
  <input type={type} className={`${className} sk`} readOnly tabIndex={-1} />
);

const Selector = ({ className = '', texto = 'Seleccione...' }) => (
  <select className={`${className} sk`} tabIndex={-1} value="" onChange={() => {}}>
    <option value="">{texto}</option>
  </select>
);

const ANCHOS = ['72%', '58%', '84%', '64%', '76%', '52%'];
const ancho = (fila, col) => ANCHOS[(fila + col) % ANCHOS.length];
const filas = (n) => Array.from({ length: n }, (_, i) => i);

/* ── Inicio: calendario + registro de paciente ── */
export function SkeletonInicio() {
  const esMovil = useEsMovil();
  return (
    <div className="main-container">
      <div className="calendar-section">
        <div className="calendar-header">
          <h2><Sk>Calendario de Citas</Sk></h2>
          <div className="calendar-actions">
            <Intro />
            <Boton className="agendar-cita-btn">Agendar Cita</Boton>
          </div>
        </div>
        <div className="color-legend">
          <h4><Sk>Doctores:</Sk></h4>
          <div className="legend-items">
            <div className="legend-item">
              <div className="legend-color sk" />
              <span><Sk>Dr. Profesional</Sk></span>
            </div>
          </div>
        </div>
        <div className="calendar-container sk-calendario">
          <FullCalendar
            plugins={[dayGridPlugin]}
            initialView="dayGridMonth"
            height={esMovil ? 'auto' : undefined}
            headerToolbar={{ left: 'prev,next today', center: 'title', right: 'dayGridMonth,dayGridWeek,dayGridDay' }}
            events={[]}
            locale="es"
            buttonText={{ today: 'Hoy', month: 'Mes', week: 'Semana', day: 'Día' }}
            titleFormat={{ month: 'long', year: 'numeric' }}
          />
        </div>
        <div className="citas-hoy-section">
          <h3><Sk>Citas de Hoy</Sk></h3>
          <p className="no-citas-hoy"><Sk>No hay citas programadas para hoy</Sk></p>
        </div>
      </div>

      <div className="form-section">
        <div className="patient-form-card">
          <div className="patient-form-header">
            <h2 className="patient-form-title"><Sk>Registro de Paciente</Sk></h2>
          </div>
          <div className="patient-form">
            <div className="patient-form-section">
              <h3 className="patient-form-section-title"><Sk>Información Personal</Sk></h3>
              <div className="patient-form-row">
                {['Nombre', 'Apellido', 'Cédula', 'Sexo', 'Edad'].map((etiqueta) => (
                  <div key={etiqueta} className="patient-form-group">
                    <label className="patient-form-label"><Sk>{etiqueta}</Sk></label>
                    {etiqueta === 'Sexo'
                      ? <Selector className="patient-form-input" />
                      : <Campo className="patient-form-input" />}
                  </div>
                ))}
              </div>
            </div>
            <div className="patient-form-section">
              <h3 className="patient-form-section-title"><Sk>Información de Contacto</Sk></h3>
              <div className="patient-form-row">
                {['Número de Teléfono', 'Dirección'].map((etiqueta) => (
                  <div key={etiqueta} className="patient-form-group">
                    <label className="patient-form-label"><Sk>{etiqueta}</Sk></label>
                    <Campo className="patient-form-input" />
                  </div>
                ))}
              </div>
            </div>
            <div className="patient-form-section">
              <h3 className="patient-form-section-title"><Sk>Información de la Consulta</Sk></h3>
              <div className="patient-form-row">
                {/* Igual que el formulario real: "Se atiende ahora" arranca marcado, sin fecha ni hora */}
                <div className="patient-form-group patient-form-ahora">
                  <label className="patient-form-checkbox">
                    <input type="checkbox" className="sk" checked readOnly tabIndex={-1} />
                    <Sk>Se atiende ahora</Sk>
                  </label>
                </div>
                <div className="patient-form-group">
                  <label className="patient-form-label"><Sk>Tipo de Consulta</Sk></label>
                  <Selector className="patient-form-input" />
                </div>
              </div>
              <div className="patient-form-row">
                <div className="patient-form-group patient-form-group-full">
                  <label className="patient-form-label"><Sk>Consulta/Descripción</Sk></label>
                  <textarea rows="4" className="patient-form-input sk" readOnly tabIndex={-1} />
                </div>
              </div>
            </div>
            <div className="patient-form-actions">
              <Boton className="patient-form-button">Registrar Paciente</Boton>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

/* ── Pacientes: buscador + tabla ── */
const COLUMNAS_PACIENTES = ['Nombre', 'Apellido', 'Cédula', 'Fecha', 'Consulta'];
const ACCIONES_PACIENTE = [['btn-editar', 'Editar'], ['btn-pdf', 'Expediente'], ['btn-eliminar', 'Eliminar']];

export function SkeletonPacientes() {
  return (
    <div className="tabla-container">
      <div className="search-container">
        <Campo className="search-input" />
        <Boton className="search-button">Buscar</Boton>
        <Intro />
      </div>
      <table className="tabla-pacientes">
        <thead>
          <tr>
            {[...COLUMNAS_PACIENTES, 'Acciones'].map((c) => <th key={c}><Sk>{c}</Sk></th>)}
          </tr>
        </thead>
        <tbody>
          {filas(6).map((f) => (
            <tr key={f}>
              {COLUMNAS_PACIENTES.map((c, i) => (
                <td key={c} data-label={c}
                  className={i === 0 ? 'celda-nombre' : i === 1 ? 'celda-apellido' : undefined}>
                  <Linea ancho={ancho(f, i)} />
                </td>
              ))}
              <td className="acciones-cell">
                <span className="fichas">
                  <Boton className="btn-ficha">Historia clínica</Boton>
                  <Boton className="btn-ficha btn-ficha-flecha"><svg width="10" height="6" /></Boton>
                </span>
                {ACCIONES_PACIENTE.map(([clase, texto]) => <Boton key={clase} className={clase}>{texto}</Boton>)}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/* ── Control Financiero ── */
const TablaFinanzas = ({ titulo, columnas }) => (
  <div className="table-section">
    <h3><Sk>{titulo}</Sk></h3>
    <div className="table-container">
      <table className="data-table">
        <thead>
          <tr>{columnas.map((c) => <th key={c}><Sk>{c}</Sk></th>)}</tr>
        </thead>
        <tbody>
          {filas(3).map((f) => (
            <tr key={f}>
              {columnas.map((c, i) => <td key={c}><Linea ancho={ancho(f, i)} /></td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  </div>
);

export function SkeletonFinanzas() {
  return (
    <div className="control-financiero-container">
      <div className="control-financiero-header">
        <div className="titulo-con-intro">
          <h1><Sk>Control Financiero</Sk></h1>
          <Intro />
        </div>
      </div>
      <div className="filtros-container">
        <div className="filtros-rapidos">
          {['Hoy', 'Esta Semana', 'Este Mes'].map((t) => <Boton key={t} className="filtro-btn">{t}</Boton>)}
        </div>
        <div className="filtros-personalizados">
          {['Desde:', 'Hasta:'].map((t) => (
            <div key={t} className="fecha-input">
              <label><Sk>{t}</Sk></label>
              <Campo type="date" />
            </div>
          ))}
        </div>
      </div>
      <div className="resumen-compacto">
        {['Ingresos', 'Gastos', 'Pendientes', 'Balance'].map((t) => (
          <div key={t} className="resumen-item">
            <span className="resumen-label"><Sk>{t}</Sk></span>
            <span className="resumen-valor"><Sk>$ 00.000</Sk></span>
          </div>
        ))}
      </div>
      <div className="resumen-section">
        <div className="section-header">
          <h2><Sk>Resumen Financiero</Sk></h2>
          <div className="header-actions">
            <span className="periodo"><Sk>Período: 00/00/0000 - 00/00/0000</Sk></span>
            <Boton className="btn-agregar">+ Registrar Gasto</Boton>
          </div>
        </div>
        <div className="resumen-tables">
          <TablaFinanzas titulo="Últimos Ingresos"
            columnas={['Paciente', 'Fecha', 'Tratamiento', 'Precio', 'Abonado', 'Estado']} />
          <TablaFinanzas titulo="Últimos Gastos"
            columnas={['Descripción', 'Fecha', 'Categoría', 'Proveedor', 'Total', 'Acciones']} />
        </div>
      </div>
    </div>
  );
}

/* ── Horarios de atención ── */
export function SkeletonHorarios() {
  return (
    <div className="horarios-container">
      <div className="horarios-header">
        <div className="titulo-con-intro">
          <h2><Sk>Horarios de atención</Sk></h2>
          <Intro />
        </div>
      </div>
      <div className="horarios-form">
        <label><Sk>Día</Sk><Selector texto="Lunes" /></label>
        <label><Sk>Desde</Sk><Campo type="time" /></label>
        <label><Sk>Hasta</Sk><Campo type="time" /></label>
        <label><Sk>Turno (min)</Sk><Campo type="number" /></label>
        <Boton className="horarios-agregar">Agregar</Boton>
      </div>
      <table className="horarios-tabla">
        <thead>
          <tr>
            <th><Sk>Día</Sk></th>
            <th><Sk>Horario</Sk></th>
            <th><Sk>Turnos de</Sk></th>
            <th aria-label="Acciones" />
          </tr>
        </thead>
        <tbody>
          {filas(3).map((f) => (
            <tr key={f}>
              <td><Linea ancho={ancho(f, 0)} /></td>
              <td><Linea ancho={ancho(f, 1)} /></td>
              <td><Linea ancho={ancho(f, 2)} /></td>
              <td className="horarios-acciones">
                <Boton className="horarios-editar">Editar</Boton>
                <Boton className="horarios-eliminar">Eliminar</Boton>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/* ── Mi perfil (usuario y admin) ── */
export function SkeletonPerfil() {
  return (
    <div className="perfil">
      <div className="perfil-encabezado">
        <div className="titulo-con-intro">
          <h1><Sk>Mi perfil</Sk></h1>
          <Intro />
        </div>
      </div>
      <section className="perfil-seccion">
        <h2><Sk>Datos de la cuenta</Sk></h2>
        <div className="perfil-form">
          <label className="perfil-campo">
            <span><Sk>Nombre</Sk></span>
            <Campo />
          </label>
          <label className="perfil-campo">
            <span><Sk>Correo electrónico</Sk></span>
            <Campo type="email" />
          </label>
          <div className="perfil-datos">
            {['Rol', 'Cuenta creada', 'Último ingreso'].map((t) => (
              <div key={t}><span><Sk>{t}</Sk></span><strong><Sk>00/00/0000</Sk></strong></div>
            ))}
          </div>
          <div className="perfil-acciones">
            <Boton className="perfil-btn primario">Guardar cambios</Boton>
          </div>
        </div>
      </section>
      <section className="perfil-seccion">
        <h2><Sk>Seguridad</Sk></h2>
        <div className="perfil-fila">
          <div>
            <strong><Sk>Contraseña</Sk></strong>
            <p><Sk>Al cambiarla se cierran tus otras sesiones abiertas.</Sk></p>
          </div>
          <Boton className="perfil-btn">Cambiar contraseña</Boton>
        </div>
      </section>
    </div>
  );
}

/* ── Admin ── */
const TablaAdmin = ({ columnas, cantidad = 6 }) => (
  <div className="admin-tabla-wrap">
    <table className="admin-tabla">
      <thead>
        <tr>{columnas.map((c) => <th key={c}><Sk>{c}</Sk></th>)}</tr>
      </thead>
      <tbody>
        {filas(cantidad).map((f) => (
          <tr key={f}>
            {columnas.map((c, i) => <td key={c}><Linea ancho={ancho(f, i)} /></td>)}
          </tr>
        ))}
      </tbody>
    </table>
  </div>
);

export function SkeletonAdminUsuarios() {
  return (
    <section>
      <div className="admin-titulo">
        <div className="titulo-con-intro">
          <h1><Sk>Usuarios</Sk></h1>
          <Intro />
        </div>
        <Boton className="admin-btn primario">Nuevo usuario</Boton>
      </div>
      <div className="admin-filtros">
        <div className="admin-pestanas">
          {['Todos', 'Pendientes de aprobación', 'Activos', 'Inactivos'].map((t) => <Boton key={t}>{t}</Boton>)}
        </div>
        <Campo type="search" />
      </div>
      <TablaAdmin columnas={['Nombre', 'Email', 'Rol', 'Estado', 'Fecha de alta', 'Acciones']} />
    </section>
  );
}

export function SkeletonAdminSupervision() {
  return (
    <section className="admin-solo-lectura">
      <div className="admin-titulo">
        <div className="titulo-con-intro">
          <h1><Sk>Supervisión</Sk></h1>
          <Intro />
        </div>
        <span className="admin-etiqueta-lectura"><Sk>Solo lectura</Sk></span>
      </div>
      <dl className="admin-resumen">
        {['Usuarios pendientes', 'Usuarios activos', 'Usuarios inactivos', 'Pacientes', 'Citas próximas',
          'Citas pasadas', 'Citas canceladas', 'Historias clínicas'].map((t) => (
          <div key={t}><dt><Sk>{t}</Sk></dt><dd><Sk>00</Sk></dd></div>
        ))}
      </dl>
      <div className="admin-pestanas">
        {['Pacientes', 'Citas', 'Historias clínicas', 'Actividad por usuario', 'Auditoría'].map((t) => (
          <Boton key={t}>{t}</Boton>
        ))}
      </div>
      <div className="admin-filtros">
        <label><Sk>Buscar</Sk><Campo type="search" /></label>
        <label><Sk>Profesional</Sk><Selector texto="Todos" /></label>
      </div>
      <TablaAdmin columnas={['CI', 'Nombre', 'Apellido', 'Email', 'WhatsApp']} />
      <div className="admin-paginador"><Sk>0 resultado(s)</Sk></div>
    </section>
  );
}

/* ── Fichas del paciente ── */
const Grupo = ({ etiqueta, children }) => (
  <div className="form-group">
    <label><Sk>{etiqueta}</Sk></label>
    {children}
  </div>
);

const Bloque = ({ alto }) => <span className="sk sk-bloque" style={{ height: alto }} />;

export function SkeletonHistoriaClinica() {
  return (
    <div className="historia-clinica-container">
      <div className="historia-clinica-header">
        <div className="titulo-con-intro">
          <h1><Sk>Historia Clínica — Paciente</Sk></h1>
          <Intro />
        </div>
      </div>
      <div className="historia-clinica-content">
        <div className="historia-form-section">
          <div className="section">
            <h3><Sk>Historial</Sk></h3>
            <Bloque alto="130px" />
          </div>
          <div className="paciente-fecha-row">
            <Grupo etiqueta="Paciente:"><Linea ancho="60%" /></Grupo>
            <Grupo etiqueta="Consulta:"><Selector className="form-select" /></Grupo>
          </div>
          <div className="acciones-botones-section">
            <Boton className="btn-plan-tratamiento">Plan de Tratamiento</Boton>
            <Boton className="btn-diagnostico-pronostico">Diagnóstico y Pronóstico</Boton>
          </div>
          {['Trabajo realizado', 'Información Personal', 'Antecedentes'].map((t) => (
            <div key={t} className="section">
              <h3><Sk>{t}</Sk></h3>
              <Bloque alto="70px" />
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export function SkeletonOdontograma() {
  return (
    <div className="odontograma-page">
      <div className="odontograma-page-header">
        <h1><Sk>Odontograma — Paciente</Sk></h1>
      </div>
      <div className="odontograma-shell-wrapper">
        <Bloque alto="420px" />
      </div>
      <div className="odontograma-section">
        <div className="observaciones-panel">
          <h3><Sk>Observaciones</Sk></h3>
          <Bloque alto="70px" />
        </div>
      </div>
      <div className="odontograma-section">
        <div className="acciones-panel">
          <h3><Sk>Acciones</Sk></h3>
          <div className="acciones-buttons">
            <Boton className="btn-guardar">Guardar Cambios</Boton>
            <Boton className="btn-icon-text">Recargar</Boton>
            <Boton className="btn-volver">Volver</Boton>
          </div>
        </div>
      </div>
    </div>
  );
}

// Presupuesto y Periodoncia comparten estructura: encabezado, fila de campos y una tabla
const FichaConFormulario = ({ base, titulo, campos, seccion }) => (
  <div className={`${base}-container`}>
    <div className={`${base}-header`}>
      <div className="titulo-con-intro">
        <h1><Sk>{titulo}</Sk></h1>
        <Intro />
      </div>
    </div>
    <div className={`${base}-content`}>
      <div className="form-section">
        <div className="form-row">
          {campos.map((c) => (
            <Grupo key={c} etiqueta={c}><Campo className="form-input" /></Grupo>
          ))}
        </div>
        <h3><Sk>{seccion}</Sk></h3>
        <Bloque alto="240px" />
      </div>
    </div>
  </div>
);

export const SkeletonPresupuesto = () => (
  <FichaConFormulario base="presupuesto" titulo="Presupuesto — Paciente"
    campos={['Paciente:', 'Fecha de Presupuesto:']} seccion="Tratamientos" />
);

export const SkeletonPeriodoncia = () => (
  <FichaConFormulario base="periodoncia" titulo="Periodoncia — Paciente"
    campos={['Paciente:', 'Fecha de Registro:', 'Fechas Disponibles:']} seccion="Periodontograma" />
);

export function SkeletonEditarPaciente() {
  return (
    <div className="main-container">
      <div className="form-section">
        <div className="patient-form-card">
          <div className="patient-form-header">
            <div className="titulo-con-intro">
              <h2 className="patient-form-title"><Sk>Editando: Paciente</Sk></h2>
              <Intro />
            </div>
          </div>
          <div className="patient-form">
            {[['Información Personal', ['Nombre', 'Apellido', 'Sexo', 'Edad']],
              ['Contacto', ['Cédula', 'Teléfono', 'Email']]].map(([titulo, campos]) => (
              <div key={titulo} className="patient-form-section">
                <h3 className="patient-form-section-title"><Sk>{titulo}</Sk></h3>
                <div className="patient-form-row">
                  {campos.map((c) => (
                    <div key={c} className="patient-form-group">
                      <label className="patient-form-label"><Sk>{c}</Sk></label>
                      <Campo className="patient-form-input" />
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function SkeletonEndodoncia() {
  return (
    <div className="endo-container">
      <div className="endo-header">
        <div className="titulo-con-intro">
          <h1><Sk>Endodoncia — Paciente</Sk></h1>
          <Intro />
        </div>
      </div>
      <div className="endo-cuerpo">
        <aside className="endo-fichas">
          <Boton className="endo-btn-nueva">Nueva ficha</Boton>
          {filas(3).map((f) => <p key={f}><Linea ancho={ancho(f, 0)} /></p>)}
        </aside>
        <div className="endo-form">
          <section className="endo-seccion">
            <label><Sk>Diente a tratar *</Sk></label>
            <Selector className="endo-select" texto="Elegí el diente" />
          </section>
          {['Motivo de consulta *', 'Sensibilidad', 'Examen clínico', 'Examen radiográfico'].map((t) => (
            <section key={t} className="endo-seccion">
              <h3><Sk>{t}</Sk></h3>
              <div className="endo-opciones">
                {['Opción', 'Otra opción', 'Opción'].map((o, i) => <Boton key={i} className="endo-opcion">{o}</Boton>)}
              </div>
            </section>
          ))}
        </div>
      </div>
    </div>
  );
}

export function SkeletonOrtodoncia() {
  return (
    <div className="endo-container">
      <div className="endo-header">
        <div className="titulo-con-intro">
          <h1><Sk>Ortodoncia — Paciente</Sk></h1>
          <Intro />
        </div>
      </div>
      <div className="endo-form orto-form">
        <section className="endo-seccion">
          <h3><Sk>Estudios complementarios</Sk></h3>
          <div className="orto-estudios">
            {['Fotos', 'Imagenología'].map((t) => (
              <div key={t} className="orto-estudio">
                <h4><Sk>{t}</Sk></h4>
                <Bloque alto="90px" />
              </div>
            ))}
          </div>
        </section>
        {['Preparación / pretratamiento', 'Instalación', 'Primera fase: alineación y nivelamiento'].map((t) => (
          <section key={t} className="endo-seccion">
            <h3><Sk>{t}</Sk></h3>
            <Bloque alto="56px" />
          </section>
        ))}
      </div>
    </div>
  );
}
