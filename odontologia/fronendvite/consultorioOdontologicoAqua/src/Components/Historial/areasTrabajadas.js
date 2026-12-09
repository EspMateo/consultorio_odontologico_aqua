// Áreas que el backend registra solas al guardar cada ficha (ActividadPacienteService.AREAS).
// `ruta`: pestaña del paciente que se abre al tocar el área; sin ruta, se abre dentro de la historia.
export const AREAS_TRABAJADAS = {
  ODONTOGRAMA: { nombre: 'Odontograma', ruta: 'odontograma' },
  PERIODONTOGRAMA: { nombre: 'Periodontograma', ruta: 'periodontograma' },
  PERIODONCIA: { nombre: 'Periodoncia', ruta: 'periodoncia' },
  ENDODONCIA: { nombre: 'Endodoncia', ruta: 'endodoncia' },
  ORTODONCIA: { nombre: 'Ortodoncia', ruta: 'ortodoncia' },
  DIAGNOSTICO: { nombre: 'Diagnóstico' },
  PLAN_TRATAMIENTO: { nombre: 'Plan de tratamiento' },
  PRESUPUESTO: { nombre: 'Presupuesto', ruta: 'presupuesto' },
  ANEXOS: { nombre: 'Anexos' },
};

export const nombreArea = (codigo) => AREAS_TRABAJADAS[codigo]?.nombre || codigo;
