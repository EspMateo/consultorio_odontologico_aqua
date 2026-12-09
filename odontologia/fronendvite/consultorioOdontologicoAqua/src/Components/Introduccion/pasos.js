// Pasos de la introducción de cada pantalla. Un paso sin selector se muestra
// centrado; si el elemento no está en pantalla, el paso se saltea.

export const PASOS_INICIO = [
  {
    selector: '.calendar-container',
    titulo: 'Calendario',
    texto: 'En la vista Mes cada día con citas muestra cuántas tiene. Hacé clic en un día para ver sus citas; Semana y Día muestran cada cita.',
  },
  {
    selector: '.agendar-cita-btn',
    titulo: 'Agendar cita',
    texto: 'Crea una cita para un paciente ya registrado, en uno de los horarios libres.',
  },
  {
    selector: '.color-legend',
    titulo: 'Profesionales',
    texto: 'Cada profesional tiene un color, y sus citas se muestran con ese color.',
  },
  {
    selector: '.citas-hoy-section',
    titulo: 'Citas de hoy',
    texto: 'Las citas del día, con botones para editarlas o eliminarlas. Las que llegaron por el bot dicen "(WhatsApp)".',
  },
  {
    selector: '.patient-form-card',
    titulo: 'Registro de paciente',
    texto: 'Carga un paciente nuevo. Si la cédula ya está registrada, te avisa y no deja guardarlo.',
  },
  {
    selector: '.patient-form-ahora',
    titulo: 'Se atiende ahora',
    texto: 'Marcado, la consulta queda como una cita de hoy. Desmarcado, elegís la fecha y la hora para agendarla.',
  },
  {
    selector: '.patient-form-button',
    titulo: 'Registrar',
    texto: 'Guarda el paciente y crea su cita.',
  },
];

export const PASOS_PACIENTES = [
  { selector: '.search-container', titulo: 'Buscar', texto: 'Buscá un paciente por nombre, apellido o cédula.' },
  { selector: '.tabla-pacientes', titulo: 'Pacientes', texto: 'Todos los pacientes del consultorio, con la fecha y el motivo de la consulta.' },
  { selector: '.tabla-pacientes .fichas', titulo: 'Fichas', texto: 'El botón abre la historia clínica (consultas, exámenes, diagnóstico y anexos). La flecha despliega odontograma, presupuesto y los tratamientos activos del paciente (los que se cargan en el plan de tratamiento).' },
  { selector: '.tabla-pacientes .btn-editar', titulo: 'Editar', texto: 'Cambiar los datos personales y de contacto.' },
  { selector: '.tabla-pacientes .btn-eliminar', titulo: 'Eliminar', texto: 'Borra al paciente. Pide confirmación y no se puede deshacer.' },
  { selector: '.tabla-pacientes .btn-pdf', titulo: 'Expediente', texto: 'Descarga un PDF con la información del paciente.' },
];

export const PASOS_HISTORIA_CLINICA = [
  {
    selector: '#hc-historial',
    titulo: 'Historial',
    texto: 'Todas las historias del paciente, de la más nueva a la más vieja: fecha, qué se le hizo, áreas trabajadas y quién lo atendió. Las áreas salen solas de lo que se guardó ese día en cada ficha; tocá una para abrir esa pestaña en esa fecha. Tocá una fila para ver el detalle; "Ver" la abre completa en el formulario.',
  },
  {
    selector: '#hc-trabajo',
    titulo: 'Trabajo realizado',
    texto: 'Escribí qué se le hizo al paciente en esta consulta. Es lo que se resume en el historial.',
  },
  {
    selector: '.paciente-fecha-row',
    titulo: 'Paciente y consulta',
    texto: 'Cada historia clínica corresponde a una cita. Elegí la consulta; con "+ Atención sin turno" se crea una cita para ahora.',
  },
  {
    selector: '.acciones-botones-section',
    titulo: 'Plan y diagnóstico',
    texto: 'Abren el plan de tratamiento y el diagnóstico y pronóstico del paciente.',
  },
  {
    selector: '.hc-secciones-barra',
    titulo: 'Secciones',
    texto: 'Lleva directo a cada parte de la historia. Con las flechas se recorre la barra.',
  },
  {
    selector: '#hc-antecedentes',
    titulo: 'Antecedentes',
    texto: 'Es obligatoria para guardar. Si el paciente no tiene, escribí "Sin antecedentes".',
  },
  {
    selector: '#hc-anexos',
    titulo: 'Anexos',
    texto: 'PDFs, radiografías o fotos del paciente, de hasta 20 MB cada uno. Se pueden ver, descargar y eliminar.',
  },
  {
    selector: '.historia-clinica-container .acciones-section',
    titulo: 'Guardar',
    texto: 'Guarda la historia de la consulta elegida. Si esa consulta ya tenía historia, la actualiza.',
  },
];

export const PASOS_PERIODONCIA = [
  {
    selector: '.periodoncia-content .form-row',
    titulo: 'Paciente y fecha',
    texto: 'En "Fechas disponibles" están las fichas guardadas antes: elegí una para verla o modificarla.',
  },
  { selector: '.tipo-ficha-section', titulo: 'Tipo de ficha', texto: 'Inicial, reevaluación o control periódico.' },
  {
    selector: '.indice-placa-section',
    titulo: 'Índice de placa',
    texto: 'Marcá dónde hay placa en cada diente y el porcentaje se calcula solo. Los dientes ausentes en el odontograma no se pueden marcar.',
  },
  { selector: '.indice-sarro-section', titulo: 'Índice de sarro', texto: 'Lo mismo para el sarro.' },
  { selector: '.observaciones-section', titulo: 'Observaciones', texto: 'Notas libres sobre la ficha.' },
  {
    selector: '.periodoncia-container .botones-container',
    titulo: 'Guardar',
    texto: 'Guardar crea una ficha nueva; Modificar actualiza la ficha elegida. Periodontograma abre el del paciente.',
  },
];

export const PASOS_PRESUPUESTO = [
  { selector: '.presupuesto-content .form-row', titulo: 'Paciente y fecha', texto: 'El presupuesto es por paciente.' },
  {
    selector: '.btn-agregar-tratamiento',
    titulo: 'Agregar tratamiento',
    texto: 'Agrega una fila. Elegí un tratamiento de la lista, que trae su precio, o "Otro" para escribirlo.',
  },
  {
    selector: '.tratamientos-list',
    titulo: 'Tratamientos',
    texto: 'Cargá lo abonado y marcá si está pagado; la deuda de cada tratamiento se calcula sola.',
  },
  { selector: '.presupuesto-container .resumen-section', titulo: 'Resumen', texto: 'Total del presupuesto, lo abonado y la deuda.' },
  {
    selector: '.presupuesto-container .acciones-section',
    titulo: 'Guardar',
    texto: 'Guarda el presupuesto. Si el paciente ya tenía uno, lo actualiza.',
  },
];

export const PASOS_FINANZAS = [
  {
    selector: '.filtros-container',
    titulo: 'Período',
    texto: 'Hoy, esta semana, este mes o un rango de fechas. Todo lo de abajo se calcula para ese período.',
  },
  { selector: '.resumen-compacto', titulo: 'Totales', texto: 'Ingresos, gastos, lo que falta cobrar y el balance del período.' },
  { selector: '.btn-agregar', titulo: 'Registrar gasto', texto: 'Carga un gasto del consultorio: descripción, precio, cantidad, categoría y proveedor.' },
  {
    selector: '.resumen-tables',
    titulo: 'Movimientos',
    texto: 'Los últimos ingresos, que salen de los presupuestos, y los últimos gastos. Los gastos se eliminan desde Acciones.',
  },
];

export const PASOS_HORARIOS = [
  {
    selector: '.horarios-form',
    titulo: 'Agregar horario',
    texto: 'Elegí el día, desde y hasta qué hora atendés, y cuánto dura cada turno.',
  },
  {
    selector: '.horarios-tabla',
    titulo: 'Horarios cargados',
    texto: 'Editar los vuelve a cargar en el formulario. Los horarios de un mismo día no se pueden superponer.',
  },
  {
    titulo: 'Bot de WhatsApp',
    texto: 'Los turnos que ofrece el bot salen de estos horarios, descontando las citas que ya tenés agendadas.',
  },
];

export const PASOS_PERFIL = [
  {
    selector: '.perfil-form',
    titulo: 'Datos de la cuenta',
    texto: 'Podés cambiar tu nombre. El correo es tu usuario para ingresar y no se puede cambiar.',
  },
  { selector: '.perfil-fila', titulo: 'Contraseña', texto: 'Al cambiarla se cierran tus otras sesiones abiertas.' },
];

export const PASOS_EDITAR_PACIENTE = [
  { selector: '.patient-form', titulo: 'Datos del paciente', texto: 'Modificá lo que haga falta. La cédula tiene que tener al menos 7 dígitos.' },
  { selector: '.patient-form-actions', titulo: 'Guardar', texto: 'Guarda los cambios y vuelve a la lista de pacientes.' },
];

export const PASOS_ADMIN_USUARIOS = [
  {
    selector: '.admin-titulo .admin-btn.primario',
    titulo: 'Nuevo usuario',
    texto: 'Crea una cuenta. Le llega por mail una contraseña temporal que tiene que cambiar al entrar.',
  },
  {
    selector: '.admin-filtros .admin-pestanas',
    titulo: 'Estados',
    texto: '"Pendientes de aprobación" son quienes se registraron y validaron su mail: aprobalos o rechazalos desde Acciones.',
  },
  { selector: '.admin-filtros input[type="search"]', titulo: 'Buscar', texto: 'Por nombre o email.' },
  {
    selector: '.admin-tabla',
    titulo: 'Acciones',
    texto: 'Editar, dar de baja, reactivar o resetear la contraseña. Los usuarios nunca se borran: dados de baja conservan sus citas e historias.',
  },
];

export const PASOS_ADMIN_SUPERVISION = [
  {
    titulo: 'Solo lectura',
    texto: 'Vista global de todos los usuarios para controlar o resolver inconvenientes. Desde acá no se puede modificar nada.',
  },
  { selector: '.admin-resumen', titulo: 'Resumen', texto: 'Cantidad de usuarios, pacientes, citas e historias clínicas.' },
  { selector: '.admin-solo-lectura > .admin-pestanas', titulo: 'Secciones', texto: 'Pacientes, citas, historias clínicas, actividad por usuario y auditoría.' },
  {
    selector: '.admin-solo-lectura .admin-tabla',
    titulo: 'Detalle',
    texto: 'Hacé clic en una fila para ver el detalle. Abrir un paciente o una historia clínica queda registrado en Auditoría.',
  },
];

export const PASOS_ENDODONCIA = [
  { selector: '.endo-fichas', titulo: 'Fichas', texto: 'Las fichas guardadas del paciente, una por diente. Tocá una para verla o modificarla, o "Nueva ficha" para empezar otra.' },
  { selector: '.endo-seccion-diente', titulo: 'Diente', texto: 'El diente a tratar, con numeración FDI (permanentes y temporales).' },
  { selector: '.endo-seccion-motivo', titulo: 'Motivo de consulta', texto: 'Se pueden marcar varios. Si marcás Dolor aparecen sus características; con Otros podés escribir el motivo.' },
  { selector: '.endo-seccion-dolor', titulo: 'Dolor', texto: 'Si es localizado o difuso, la zona, y cómo se comporta cuando es provocado o espontáneo.' },
  { selector: '.endo-seccion-sensibilidad', titulo: 'Sensibilidad', texto: 'Al frío, al calor o a la masticación.' },
  { selector: '.endo-seccion-tumefaccion', titulo: 'Tumefacción', texto: 'Facial, intraoral o fístula. "No presenta" desmarca las demás.' },
  { selector: '.endo-seccion-clinico', titulo: 'Examen clínico', texto: 'Se pueden marcar varios hallazgos. "Aspecto normal" desmarca los demás; con Otro podés escribirlo.' },
  { selector: '.endo-seccion-perirradicular', titulo: 'Examen perirradicular y periodontal', texto: 'Movilidad (si hay, elegí el grado del 1 al 3), palpación y bolsa, y percusión vertical u horizontal.' },
  { selector: '.endo-seccion-pulpar', titulo: 'Sensibilidad pulpar', texto: 'Respuesta al frío y al calor (cesa, persiste o alivia) y los demás tests que se hicieron.' },
  { selector: '.endo-seccion-radiografico', titulo: 'Examen radiográfico', texto: 'Cómo se ve la cámara pulpar en la radiografía, y el nombre de cada conducto con su descripción. "Agregar fila" suma más si hacen falta; las filas vacías no se guardan.' },
  { selector: '.endo-seccion-tejidos', titulo: 'Tejidos perirradiculares', texto: 'Normal, ensanche de ligamento u otros (con texto).' },
  { selector: '.endo-acciones', titulo: 'Guardar', texto: 'Guarda la ficha. Eliminar aparece cuando estás viendo una ficha guardada.' },
];

export const PASOS_ORTODONCIA = [
  { selector: '.orto-estudio-fotos', titulo: 'Fotos', texto: 'Subí las fotos del paciente arrastrándolas o con un click. Las primeras se ven en miniatura; tocá una para verla grande y pasar a las demás con las flechas.' },
  { selector: '.orto-estudio-imagenologia', titulo: 'Imagenología', texto: 'Radiografías y otros estudios por imagen, con la misma forma de subir y ver.' },
  { selector: '.orto-seccion-0', titulo: 'Preparación / pretratamiento', texto: 'Texto libre con lo que haga falta antes de instalar la aparatología.' },
  { selector: '.orto-seccion-1', titulo: 'Instalación', texto: 'El tipo de brackets y los arcos que se colocan.' },
  { selector: '.orto-seccion-2', titulo: 'Fases', texto: 'Para cada fase del tratamiento, el arco usado; la primera tiene además un campo de observaciones.' },
  { selector: '.orto-seccion-5', titulo: 'Contenciones', texto: 'Las contenciones indicadas al terminar.' },
  { selector: '.endo-acciones', titulo: 'Guardar', texto: 'Guarda la ficha de ortodoncia del paciente. Los archivos se guardan solos al subirlos.' },
];
