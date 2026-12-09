import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import axios from 'axios';
import { buildApiUrl } from '../../config';
import BotonIntroduccion from '../Introduccion/Introduccion';
import { PASOS_ORTODONCIA } from '../Introduccion/pasos';
import AnexosHistoria from '../Anexos/AnexosHistoria';
import '../Endodoncia/Endodoncia.css';
import './Ortodoncia.css';

const MAXIMO_TEXTO = 5000;

// Secciones de la ficha: [título, [[campo, etiqueta], ...]]
const SECCIONES = [
  ['Preparación / pretratamiento', [['preparacion', null]]],
  ['Instalación', [['tipoBrackets', 'Tipo de brackets'], ['arcos', 'Arcos']]],
  ['Primera fase: alineación y nivelamiento', [['alineacionArco', 'Arco'], ['alineacionObservaciones', 'Observaciones']]],
  ['Segunda fase: cierre de espacios', [['cierreEspaciosArco', 'Arco']]],
  ['Tercera fase: asentamiento', [['asentamientoArco', 'Arco']]],
  ['Contenciones', [['contenciones', null]]],
];
const CAMPOS = SECCIONES.flatMap(([, campos]) => campos.map(([campo]) => campo));
const FICHA_VACIA = Object.fromEntries(CAMPOS.map((c) => [c, '']));
const fichaDesdeDTO = (dto) => Object.fromEntries(CAMPOS.map((c) => [c, dto?.[c] || '']));

const mensajeDeError = (err, porDefecto) => {
  const data = err.response?.data;
  if (typeof data === 'string' && data) return data;
  if (data?.error) return data.error;
  return porDefecto;
};

export default function Ortodoncia() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const [paciente, setPaciente] = useState(location.state?.paciente || null);
  const [ficha, setFicha] = useState(FICHA_VACIA);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    setCargando(true);
    axios.get(buildApiUrl(`ortodoncia/paciente/${id}`))
      .then((res) => setFicha(fichaDesdeDTO(res.data)))
      .catch((err) => setError(mensajeDeError(err, 'No se pudo cargar la ficha de ortodoncia.')))
      .finally(() => setCargando(false));
  }, [id]);

  useEffect(() => {
    if (String(paciente?.id) === String(id)) return;
    axios.get(buildApiUrl(`pacientes/${id}`))
      .then((res) => setPaciente(res.data))
      .catch(() => {});
  }, [id, paciente?.id]);

  const guardar = async () => {
    setGuardando(true);
    setError('');
    try {
      const res = await axios.put(buildApiUrl(`ortodoncia/paciente/${id}`), ficha);
      setFicha(fichaDesdeDTO(res.data));
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo guardar la ficha.'));
    } finally {
      setGuardando(false);
    }
  };

  const nombrePaciente = paciente ? ` — ${paciente.name} ${paciente.lastname}` : '';
  const pacienteAnexos = paciente || { id };

  return (
    <div className="endo-container">
      <div className="endo-header">
        <div className="titulo-con-intro">
          <h1>Ortodoncia{nombrePaciente}</h1>
          <BotonIntroduccion pasos={PASOS_ORTODONCIA} />
        </div>
      </div>

      <div className="endo-form orto-form">
        {error && <div className="endo-error">{error}</div>}

        <section className="endo-seccion orto-seccion-estudios">
          <h3>Estudios complementarios</h3>
          <div className="orto-estudios">
            <div className="orto-estudio orto-estudio-fotos">
              <h4>Fotos</h4>
              <AnexosHistoria paciente={pacienteAnexos} categoria="ORTODONCIA_FOTOS" miniaturas />
            </div>
            <div className="orto-estudio orto-estudio-imagenologia">
              <h4>Imagenología</h4>
              <AnexosHistoria paciente={pacienteAnexos} categoria="ORTODONCIA_IMAGENOLOGIA" miniaturas />
            </div>
          </div>
        </section>

        {SECCIONES.map(([titulo, campos], i) => (
          <section key={titulo} className={`endo-seccion orto-seccion-${i}`}>
            <h3>{titulo}</h3>
            {campos.map(([campo, etiqueta]) => (
              <div key={campo} className="orto-campo">
                {etiqueta && <span>{etiqueta}</span>}
                <textarea
                  className="endo-input orto-texto"
                  value={ficha[campo]}
                  onChange={(e) => {
                    const valor = e.target.value;
                    setFicha((prev) => ({ ...prev, [campo]: valor }));
                  }}
                  rows={etiqueta ? 2 : 3}
                  maxLength={MAXIMO_TEXTO}
                  disabled={cargando}
                  aria-label={etiqueta ? `${titulo}: ${etiqueta}` : titulo}
                />
              </div>
            ))}
          </section>
        ))}

        <div className="endo-acciones">
          <button type="button" className="endo-btn-secundario" onClick={() => navigate('/dashboard/pacientes')}>
            Volver
          </button>
          <button type="button" className="endo-btn-guardar" onClick={guardar} disabled={guardando || cargando}>
            {guardando ? 'Guardando...' : 'Guardar'}
          </button>
        </div>
      </div>
    </div>
  );
}
