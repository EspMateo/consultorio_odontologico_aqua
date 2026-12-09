import React, { useCallback, useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import BotonIntroduccion from '../Introduccion/Introduccion';
import { PASOS_ENDODONCIA } from '../Introduccion/pasos';
import './Endodoncia.css';

// Numeración FDI: permanentes 11-48, temporales 51-85
const cuadrante = (c, cantidad) => Array.from({ length: cantidad }, (_, i) => c * 10 + i + 1);
const GRUPOS_DIENTES = [
  { titulo: 'Superior derecho', dientes: cuadrante(1, 8) },
  { titulo: 'Superior izquierdo', dientes: cuadrante(2, 8) },
  { titulo: 'Inferior izquierdo', dientes: cuadrante(3, 8) },
  { titulo: 'Inferior derecho', dientes: cuadrante(4, 8) },
  { titulo: 'Temporales superior derecho', dientes: cuadrante(5, 5) },
  { titulo: 'Temporales superior izquierdo', dientes: cuadrante(6, 5) },
  { titulo: 'Temporales inferior izquierdo', dientes: cuadrante(7, 5) },
  { titulo: 'Temporales inferior derecho', dientes: cuadrante(8, 5) },
];

// Códigos que espera el backend (FichaEndodonciaService) y su texto
const MOTIVOS = [
  ['DOLOR', 'Dolor'], ['CARIES', 'Caries'], ['TRAUMATISMO', 'Traumatismo'],
  ['ESTETICA', 'Estética'], ['OTROS', 'Otros'],
];
const DOLOR_TIPOS = [['LOCALIZADO', 'Localizado'], ['DIFUSO', 'Difuso']];
const DOLOR_PROVOCADO = [['CESA_INMEDIATAMENTE', 'Cesa inmediatamente'], ['PERSISTE', 'Persiste']];
const DOLOR_ESPONTANEO = [['INTERMITENTE', 'Intermitente'], ['CONTINUO', 'Continuo']];
const SENSIBILIDAD = [['FRIO', 'Frío'], ['CALOR', 'Calor'], ['MASTICACION', 'Masticación']];
const TUMEFACCION = [['FACIAL', 'Facial'], ['INTRAORAL', 'Intraoral'], ['FISTULA', 'Fístula'], ['NO_PRESENTA', 'No presenta']];
const EXAMEN_CLINICO = [
  ['NORMAL', 'Aspecto normal'], ['CARIES', 'Con caries'], ['FRACTURADO', 'Fracturado'],
  ['CAMBIO_COLOR', 'Cambio de color'], ['RESTAURADO', 'Restaurado'],
  ['COMUNICACION_BUCOCAMERAL', 'Comunicación bucocameral'], ['SANGRADO', 'Sangrado'], ['OTRO', 'Otro'],
];
const MOVILIDAD = [['SI', 'Sí'], ['NO', 'No']];
const GRADOS = [['1', 'Grado 1'], ['2', 'Grado 2'], ['3', 'Grado 3']];
const PALPACION_BOLSA = [['PALPACION', 'Palpación'], ['BOLSA', 'Bolsa']];
const PERCUSION = [['VERTICAL', 'Vertical'], ['HORIZONTAL', 'Horizontal']];
const TEST_TERMICO = [['CESA', 'Cesa'], ['PERSISTE', 'Persiste'], ['ALIVIA', 'Alivia']];
const TESTS_PULPARES = [
  ['FRESADO', 'Test de fresado'], ['MORDIDA', 'Test de mordida'],
  ['ELECTRICO', 'Test eléctrico'], ['ANESTESIA', 'Test de anestesia'],
];
const TEJIDOS_PERIRRADICULARES = [['NORMAL', 'Normal'], ['ENSANCHE_LIGAMENTO', 'Ensanche de ligamento'], ['OTROS', 'Otros']];

// Examen radiográfico: filas de conducto (nombre + descripción); siempre al menos 4
const FILAS_RADIOGRAFICAS = 4;
const MAXIMO_FILAS_RADIOGRAFICAS = 30;
const filaVacia = () => ({ nombre: '', descripcion: '' });
const completarFilas = (items) => {
  const filas = (items || []).map((i) => ({ nombre: i.nombre || '', descripcion: i.descripcion || '' }));
  while (filas.length < FILAS_RADIOGRAFICAS) filas.push(filaVacia());
  return filas;
};

const CAMARA_PULPAR = [
  ['NORMAL', 'Normal'], ['AMPLIA', 'Amplia'], ['ATRESICA', 'Atrésica'],
  ['CALCIFICADA', 'Calcificada'], ['CALCULOS', 'Cálculos'], ['OBTURADA', 'Obturada'],
];

const FICHA_VACIA = {
  diente: '',
  motivos: [],
  motivoOtro: '',
  dolorTipo: '',
  dolorZona: '',
  dolorProvocado: '',
  dolorEspontaneo: '',
  sensibilidad: [],
  tumefaccion: [],
  examenClinico: [],
  examenClinicoOtro: '',
  movilidad: '', // 'SI' | 'NO' | ''
  movilidadGrado: '',
  palpacionBolsa: [],
  percusion: [],
  testFrio: '',
  testCalor: '',
  testsPulpares: [],
  camaraPulpar: [],
  radiograficoItems: completarFilas([]),
  tejidosPerirradiculares: [],
  tejidosPerirradicularesOtro: '',
};

const fichaDesdeDTO = (f) => ({
  diente: String(f.diente),
  motivos: f.motivos || [],
  motivoOtro: f.motivoOtro || '',
  dolorTipo: f.dolorTipo || '',
  dolorZona: f.dolorZona || '',
  dolorProvocado: f.dolorProvocado || '',
  dolorEspontaneo: f.dolorEspontaneo || '',
  sensibilidad: f.sensibilidad || [],
  tumefaccion: f.tumefaccion || [],
  examenClinico: f.examenClinico || [],
  examenClinicoOtro: f.examenClinicoOtro || '',
  movilidad: f.movilidad === true ? 'SI' : f.movilidad === false ? 'NO' : '',
  movilidadGrado: f.movilidadGrado ? String(f.movilidadGrado) : '',
  palpacionBolsa: f.palpacionBolsa || [],
  percusion: f.percusion || [],
  testFrio: f.testFrio || '',
  testCalor: f.testCalor || '',
  testsPulpares: f.testsPulpares || [],
  camaraPulpar: f.camaraPulpar || [],
  radiograficoItems: completarFilas(f.radiograficoItems),
  tejidosPerirradiculares: f.tejidosPerirradiculares || [],
  tejidosPerirradicularesOtro: f.tejidosPerirradicularesOtro || '',
});

const formatearFecha = (valor) => {
  const [fecha] = String(valor).split('T');
  const [a, m, d] = fecha.split('-');
  return `${d}/${m}/${a}`;
};

const mensajeDeError = (err, porDefecto) => {
  const data = err.response?.data;
  if (typeof data === 'string' && data) return data;
  return data?.error || data?.message || porDefecto;
};

// Grupo de opciones clickeables. multiple: se pueden marcar varias;
// si no, una sola (tocarla de nuevo la desmarca). exclusiva: código que
// no se combina con los demás (ej. "No presenta").
function Opciones({ opciones, valor, onCambiar, multiple = false, exclusiva = null, etiqueta }) {
  const marcada = (codigo) => (multiple ? valor.includes(codigo) : valor === codigo);

  const tocar = (codigo) => {
    // Funciones del valor anterior, para no perder clicks seguidos
    if (!multiple) {
      onCambiar((previo) => (previo === codigo ? '' : codigo));
      return;
    }
    onCambiar((previo) => {
      if (previo.includes(codigo)) return previo.filter((v) => v !== codigo);
      if (codigo === exclusiva) return [codigo];
      return [...previo.filter((v) => v !== exclusiva), codigo];
    });
  };

  return (
    <div className="endo-opciones" role="group" aria-label={etiqueta}>
      {opciones.map(([codigo, texto]) => (
        <button
          key={codigo}
          type="button"
          aria-pressed={marcada(codigo)}
          className={`endo-opcion${marcada(codigo) ? ' seleccionada' : ''}`}
          onClick={() => tocar(codigo)}
        >
          {texto}
        </button>
      ))}
    </div>
  );
}

export default function Endodoncia() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const [paciente, setPaciente] = useState(location.state?.paciente || null);
  const [fichas, setFichas] = useState([]);
  // null = ficha nueva; si no, el id de la ficha que se está editando
  const [fichaId, setFichaId] = useState(null);
  const [ficha, setFicha] = useState(FICHA_VACIA);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');
  const [confirmarBorrado, setConfirmarBorrado] = useState(false);

  const cargar = useCallback(async () => {
    setCargando(true);
    try {
      const res = await axios.get(buildApiUrl(`endodoncia/paciente/${id}`));
      setFichas(res.data);
      return res.data;
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudieron cargar las fichas de endodoncia.'));
    } finally {
      setCargando(false);
    }
  }, [id]);

  // Desde el historial de la historia clínica llega la fecha del cambio:
  // se abre la ficha creada o modificada ese día
  const fechaPedida = location.state?.fecha;
  useEffect(() => {
    cargar().then((lista) => {
      const delDia = fechaPedida && lista?.find((f) => [f.fechaCreacion, f.fechaActualizacion]
        .some((fecha) => String(fecha || '').slice(0, 10) === fechaPedida));
      if (delDia) abrir(delDia);
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cargar, fechaPedida]);

  useEffect(() => {
    if (String(paciente?.id) === String(id)) return;
    axios.get(buildApiUrl(`pacientes/${id}`))
      .then((res) => setPaciente(res.data))
      .catch(() => {});
  }, [id, paciente?.id]);

  // Acepta el valor nuevo o una función del valor anterior
  const cambiar = (campo) => (valor) => setFicha((prev) => ({
    ...prev,
    [campo]: typeof valor === 'function' ? valor(prev[campo]) : valor,
  }));

  const nueva = () => {
    setFichaId(null);
    setFicha(FICHA_VACIA);
    setError('');
  };

  const abrir = (f) => {
    setFichaId(f.id);
    setFicha(fichaDesdeDTO(f));
    setError('');
  };

  const conDolor = ficha.motivos.includes('DOLOR');

  const cambiarFila = (indice, campo, valor) => setFicha((prev) => ({
    ...prev,
    radiograficoItems: prev.radiograficoItems.map((f, i) => (i === indice ? { ...f, [campo]: valor } : f)),
  }));
  const agregarFila = () => setFicha((prev) => ({
    ...prev,
    radiograficoItems: [...prev.radiograficoItems, filaVacia()],
  }));
  const quitarFila = (indice) => setFicha((prev) => ({
    ...prev,
    radiograficoItems: prev.radiograficoItems.filter((_, i) => i !== indice),
  }));

  const guardar = async () => {
    if (!ficha.diente) {
      setError('Elegí el diente a tratar.');
      return;
    }
    if (!ficha.motivos.length) {
      setError('Elegí al menos un motivo de consulta.');
      return;
    }
    if (ficha.motivos.includes('OTROS') && !ficha.motivoOtro.trim()) {
      setError('Escribí el motivo en "Otros".');
      return;
    }
    if (ficha.examenClinico.includes('OTRO') && !ficha.examenClinicoOtro.trim()) {
      setError('Escribí el hallazgo en "Otro" del examen clínico.');
      return;
    }
    if (ficha.tejidosPerirradiculares.includes('OTROS') && !ficha.tejidosPerirradicularesOtro.trim()) {
      setError('Escribí el hallazgo en "Otros" de los tejidos perirradiculares.');
      return;
    }
    if (ficha.movilidad === 'SI' && !ficha.movilidadGrado) {
      setError('Elegí el grado de movilidad.');
      return;
    }
    setGuardando(true);
    setError('');
    const datos = {
      ...ficha,
      diente: Number(ficha.diente),
      dolorTipo: ficha.dolorTipo || null,
      dolorProvocado: ficha.dolorProvocado || null,
      dolorEspontaneo: ficha.dolorEspontaneo || null,
      movilidad: ficha.movilidad === 'SI' ? true : ficha.movilidad === 'NO' ? false : null,
      movilidadGrado: ficha.movilidad === 'SI' ? Number(ficha.movilidadGrado) : null,
      testFrio: ficha.testFrio || null,
      testCalor: ficha.testCalor || null,
      radiograficoItems: ficha.radiograficoItems.filter((i) => i.nombre.trim() || i.descripcion.trim()),
    };
    try {
      const res = fichaId
        ? await axios.put(buildApiUrl(`endodoncia/${fichaId}`), datos)
        : await axios.post(buildApiUrl(`endodoncia/paciente/${id}`), datos);
      setFichaId(res.data.id);
      setFicha(fichaDesdeDTO(res.data));
      await cargar();
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo guardar la ficha.'));
    } finally {
      setGuardando(false);
    }
  };

  const eliminar = async () => {
    setGuardando(true);
    setError('');
    try {
      await axios.delete(buildApiUrl(`endodoncia/${fichaId}`));
      setConfirmarBorrado(false);
      nueva();
      await cargar();
    } catch (err) {
      setConfirmarBorrado(false);
      setError(mensajeDeError(err, 'No se pudo eliminar la ficha.'));
    } finally {
      setGuardando(false);
    }
  };

  // Escape cierra la confirmación de borrado
  useEffect(() => {
    if (!confirmarBorrado) return undefined;
    const alTeclear = (e) => {
      if (e.key === 'Escape' && !guardando) setConfirmarBorrado(false);
    };
    window.addEventListener('keydown', alTeclear);
    return () => window.removeEventListener('keydown', alTeclear);
  }, [confirmarBorrado, guardando]);

  const nombrePaciente = paciente ? ` — ${paciente.name} ${paciente.lastname}` : '';

  return (
    <div className="endo-container">
      <div className="endo-header">
        <div className="titulo-con-intro">
          <h1>Endodoncia{nombrePaciente}</h1>
          <BotonIntroduccion pasos={PASOS_ENDODONCIA} />
        </div>
      </div>

      <div className="endo-cuerpo">
        <aside className="endo-fichas">
          <button type="button" className="endo-btn-nueva" onClick={nueva}>
            Nueva ficha
          </button>
          {cargando ? (
            <p className="endo-vacio">Cargando...</p>
          ) : fichas.length === 0 ? (
            <p className="endo-vacio">Todavía no hay fichas.</p>
          ) : (
            <ul>
              {fichas.map((f) => (
                <li key={f.id}>
                  <button
                    type="button"
                    className={`endo-ficha-item${f.id === fichaId ? ' activa' : ''}`}
                    onClick={() => abrir(f)}
                  >
                    <strong>Diente {f.diente}</strong>
                    <span>{formatearFecha(f.fechaCreacion)}</span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </aside>

        <div className="endo-form">
          {error && <div className="endo-error">{error}</div>}

          <section className="endo-seccion endo-seccion-diente">
            <label htmlFor="endo-diente">Diente a tratar *</label>
            <select
              id="endo-diente"
              className="endo-select"
              value={ficha.diente}
              onChange={(e) => cambiar('diente')(e.target.value)}
            >
              <option value="" disabled>Elegí el diente</option>
              {GRUPOS_DIENTES.map((g) => (
                <optgroup key={g.titulo} label={g.titulo}>
                  {g.dientes.map((d) => <option key={d} value={d}>{d}</option>)}
                </optgroup>
              ))}
            </select>
          </section>

          <section className="endo-seccion endo-seccion-motivo">
            <h3>Motivo de consulta *</h3>
            <Opciones
              etiqueta="Motivo de consulta"
              opciones={MOTIVOS}
              valor={ficha.motivos}
              onCambiar={cambiar('motivos')}
              multiple
            />
            {ficha.motivos.includes('OTROS') && (
              <input
                type="text"
                className="endo-input"
                value={ficha.motivoOtro}
                onChange={(e) => cambiar('motivoOtro')(e.target.value)}
                placeholder="Describí el motivo"
                maxLength={255}
              />
            )}
          </section>

          {conDolor && (
            <section className="endo-seccion endo-seccion-dolor">
              <h3>Dolor</h3>
              <div className="endo-campo">
                <span className="endo-etiqueta">Descripción</span>
                <Opciones
                  etiqueta="Descripción del dolor"
                  opciones={DOLOR_TIPOS}
                  valor={ficha.dolorTipo}
                  onCambiar={cambiar('dolorTipo')}
                />
              </div>
              <div className="endo-campo">
                <label className="endo-etiqueta" htmlFor="endo-zona">Zona</label>
                <input
                  id="endo-zona"
                  type="text"
                  className="endo-input"
                  value={ficha.dolorZona}
                  onChange={(e) => cambiar('dolorZona')(e.target.value)}
                  placeholder="Describí la zona del dolor"
                  maxLength={500}
                />
              </div>
              <div className="endo-fila">
                <div className="endo-campo">
                  <span className="endo-etiqueta">Provocado</span>
                  <Opciones
                    etiqueta="Dolor provocado"
                    opciones={DOLOR_PROVOCADO}
                    valor={ficha.dolorProvocado}
                    onCambiar={cambiar('dolorProvocado')}
                  />
                </div>
                <div className="endo-campo">
                  <span className="endo-etiqueta">Espontáneo</span>
                  <Opciones
                    etiqueta="Dolor espontáneo"
                    opciones={DOLOR_ESPONTANEO}
                    valor={ficha.dolorEspontaneo}
                    onCambiar={cambiar('dolorEspontaneo')}
                  />
                </div>
              </div>
            </section>
          )}

          <div className="endo-fila">
            <section className="endo-seccion endo-seccion-sensibilidad">
              <h3>Sensibilidad</h3>
              <Opciones
                etiqueta="Sensibilidad"
                opciones={SENSIBILIDAD}
                valor={ficha.sensibilidad}
                onCambiar={cambiar('sensibilidad')}
                multiple
              />
            </section>
            <section className="endo-seccion endo-seccion-tumefaccion">
              <h3>Tumefacción</h3>
              <Opciones
                etiqueta="Tumefacción"
                opciones={TUMEFACCION}
                valor={ficha.tumefaccion}
                onCambiar={cambiar('tumefaccion')}
                multiple
                exclusiva="NO_PRESENTA"
              />
            </section>
          </div>

          <section className="endo-seccion endo-seccion-clinico">
            <h3>Examen clínico</h3>
            <Opciones
              etiqueta="Examen clínico"
              opciones={EXAMEN_CLINICO}
              valor={ficha.examenClinico}
              onCambiar={cambiar('examenClinico')}
              multiple
              exclusiva="NORMAL"
            />
            {ficha.examenClinico.includes('OTRO') && (
              <input
                type="text"
                className="endo-input"
                value={ficha.examenClinicoOtro}
                onChange={(e) => cambiar('examenClinicoOtro')(e.target.value)}
                placeholder="Describí el hallazgo"
                maxLength={255}
              />
            )}
          </section>

          <section className="endo-seccion endo-seccion-perirradicular">
            <h3>Examen perirradicular y periodontal</h3>
            <div className="endo-fila endo-fila-3">
              <div className="endo-campo">
                <span className="endo-etiqueta">Movilidad</span>
                <Opciones
                  etiqueta="Movilidad"
                  opciones={MOVILIDAD}
                  valor={ficha.movilidad}
                  onCambiar={cambiar('movilidad')}
                />
                {ficha.movilidad === 'SI' && (
                  <Opciones
                    etiqueta="Grado de movilidad"
                    opciones={GRADOS}
                    valor={ficha.movilidadGrado}
                    onCambiar={cambiar('movilidadGrado')}
                  />
                )}
              </div>
              <div className="endo-campo">
                <span className="endo-etiqueta">Palpación y bolsa</span>
                <Opciones
                  etiqueta="Palpación y bolsa"
                  opciones={PALPACION_BOLSA}
                  valor={ficha.palpacionBolsa}
                  onCambiar={cambiar('palpacionBolsa')}
                  multiple
                />
              </div>
              <div className="endo-campo">
                <span className="endo-etiqueta">Percusión</span>
                <Opciones
                  etiqueta="Percusión"
                  opciones={PERCUSION}
                  valor={ficha.percusion}
                  onCambiar={cambiar('percusion')}
                  multiple
                />
              </div>
            </div>
          </section>

          <section className="endo-seccion endo-seccion-pulpar">
            <h3>Test de sensibilidad pulpar</h3>
            <div className="endo-fila">
              <div className="endo-campo">
                <span className="endo-etiqueta">Test térmico: frío</span>
                <Opciones
                  etiqueta="Test térmico frío"
                  opciones={TEST_TERMICO}
                  valor={ficha.testFrio}
                  onCambiar={cambiar('testFrio')}
                />
              </div>
              <div className="endo-campo">
                <span className="endo-etiqueta">Test térmico: calor</span>
                <Opciones
                  etiqueta="Test térmico calor"
                  opciones={TEST_TERMICO}
                  valor={ficha.testCalor}
                  onCambiar={cambiar('testCalor')}
                />
              </div>
            </div>
            <div className="endo-campo">
              <span className="endo-etiqueta">Otros tests</span>
              <Opciones
                etiqueta="Otros tests"
                opciones={TESTS_PULPARES}
                valor={ficha.testsPulpares}
                onCambiar={cambiar('testsPulpares')}
                multiple
              />
            </div>
          </section>

          <section className="endo-seccion endo-seccion-radiografico">
            <h3>Examen radiográfico</h3>
            <div className="endo-campo">
              <span className="endo-etiqueta">Cámara pulpar</span>
              <Opciones
                etiqueta="Cámara pulpar"
                opciones={CAMARA_PULPAR}
                valor={ficha.camaraPulpar}
                onCambiar={cambiar('camaraPulpar')}
                multiple
                exclusiva="NORMAL"
              />
            </div>
            <div className="endo-campo">
              <span className="endo-etiqueta">Nombre conducto</span>
              <div className="endo-filas-radio">
                {ficha.radiograficoItems.map((fila, i) => (
                  <div key={i} className="endo-fila-radio">
                    <input
                      type="text"
                      className="endo-input"
                      value={fila.nombre}
                      onChange={(e) => cambiarFila(i, 'nombre', e.target.value)}
                      aria-label={`Nombre del conducto ${i + 1}`}
                      maxLength={100}
                    />
                    <input
                      type="text"
                      className="endo-input"
                      value={fila.descripcion}
                      onChange={(e) => cambiarFila(i, 'descripcion', e.target.value)}
                      placeholder="Descripción"
                      aria-label={`Descripción del conducto ${i + 1}`}
                      maxLength={500}
                    />
                    {i >= FILAS_RADIOGRAFICAS ? (
                      <button type="button" className="endo-btn-quitar" onClick={() => quitarFila(i)}>
                        Quitar
                      </button>
                    ) : <span />}
                  </div>
                ))}
              </div>
              {ficha.radiograficoItems.length < MAXIMO_FILAS_RADIOGRAFICAS && (
                <button type="button" className="endo-btn-agregar" onClick={agregarFila}>
                  Agregar fila
                </button>
              )}
            </div>
          </section>

          <section className="endo-seccion endo-seccion-tejidos">
            <h3>Tejidos perirradiculares</h3>
            <Opciones
              etiqueta="Tejidos perirradiculares"
              opciones={TEJIDOS_PERIRRADICULARES}
              valor={ficha.tejidosPerirradiculares}
              onCambiar={cambiar('tejidosPerirradiculares')}
              multiple
              exclusiva="NORMAL"
            />
            {ficha.tejidosPerirradiculares.includes('OTROS') && (
              <input
                type="text"
                className="endo-input"
                value={ficha.tejidosPerirradicularesOtro}
                onChange={(e) => cambiar('tejidosPerirradicularesOtro')(e.target.value)}
                placeholder="Describí el hallazgo"
                maxLength={255}
              />
            )}
          </section>

          <div className="endo-acciones">
            <button type="button" className="endo-btn-secundario" onClick={() => navigate('/dashboard/pacientes')}>
              Volver
            </button>
            {fichaId && (
              <button
                type="button"
                className="endo-btn-eliminar"
                onClick={() => setConfirmarBorrado(true)}
                disabled={guardando}
              >
                Eliminar
              </button>
            )}
            <button type="button" className="endo-btn-guardar" onClick={guardar} disabled={guardando}>
              {guardando ? 'Guardando...' : 'Guardar'}
            </button>
          </div>
        </div>
      </div>

      {confirmarBorrado && (
        <div className="endo-modal-fondo" onClick={() => !guardando && setConfirmarBorrado(false)}>
          <div
            className="endo-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="endo-modal-titulo"
            onClick={(e) => e.stopPropagation()}
          >
            <h4 id="endo-modal-titulo">Eliminar ficha</h4>
            <p>¿Seguro que querés eliminar la ficha del diente <strong>{ficha.diente}</strong>?</p>
            <p className="endo-modal-aviso">Esta acción no se puede deshacer.</p>
            <div className="endo-modal-botones">
              <button
                type="button"
                className="endo-btn-secundario"
                onClick={() => setConfirmarBorrado(false)}
                disabled={guardando}
                autoFocus
              >
                Cancelar
              </button>
              <button type="button" className="endo-btn-confirmar" onClick={eliminar} disabled={guardando}>
                {guardando ? 'Eliminando...' : 'Eliminar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
