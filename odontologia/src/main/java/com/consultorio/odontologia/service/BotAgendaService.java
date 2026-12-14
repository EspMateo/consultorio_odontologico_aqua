package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.*;
import com.consultorio.odontologia.repository.CitaRepository;
import com.consultorio.odontologia.repository.ConversacionWhatsappRepository;
import com.consultorio.odontologia.repository.PacienteRepository;
import com.consultorio.odontologia.repository.UsuarioRepository;
import com.consultorio.odontologia.service.WhatsappClient.Opcion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Bot de WhatsApp para agendar turnos. Guarda en ConversacionWhatsapp en qué
 * paso está cada número y responde según ese paso:
 * menú → doctor → fecha → hora → datos del paciente → motivo → confirmación.
 * Los mensajes se procesan de a uno (ver WhatsappWebhookProcessor), por eso
 * dos personas no pueden confirmar el mismo turno a la vez desde el bot.
 */
@Service
public class BotAgendaService {

    public record MensajeEntrante(String telefono, String nombrePerfil, String texto, String seleccionId) {
    }

    private static final int MINUTOS_EXPIRACION = 30;
    private static final int DIAS_BUSQUEDA = 30;
    private static final int FILAS_LISTA = 10;
    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter DD_MM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Set<String> PALABRAS_MENU = Set.of("hola", "menu", "menú", "inicio", "volver", "buenas");
    private static final String PIE = "\n\n_Escribí *menu* para volver al inicio._";

    @Autowired
    private ConversacionWhatsappRepository conversacionRepository;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private CitaService citaService;

    @Autowired
    private DisponibilidadService disponibilidad;

    @Autowired
    private WhatsappClient whatsapp;

    @Value("${app.whatsapp.nombre-consultorio:Consultorio Odontológico AQUA}")
    private String nombreConsultorio;

    // Teléfono que se le pasa a quien elige "Hablar con alguien"
    @Value("${app.whatsapp.telefono-contacto:}")
    private String telefonoContacto;

    @Transactional
    public void procesar(MensajeEntrante mensaje) {
        LocalDateTime ahora = disponibilidad.ahora();
        ConversacionWhatsapp conv = conversacionRepository.findByTelefono(mensaje.telefono())
                .orElseGet(() -> {
                    ConversacionWhatsapp nueva = new ConversacionWhatsapp();
                    nueva.setTelefono(mensaje.telefono());
                    return nueva;
                });

        boolean expirada = conv.getActualizado() == null
                || conv.getActualizado().isBefore(ahora.minusMinutes(MINUTOS_EXPIRACION));
        String texto = mensaje.texto() == null ? "" : mensaje.texto().trim();

        if (expirada || PALABRAS_MENU.contains(texto.toLowerCase(ES))) {
            reiniciar(conv);
            enviarMenu(conv, mensaje.nombrePerfil());
        } else {
            String sel = mensaje.seleccionId();
            switch (conv.getEstado()) {
                case MENU -> manejarMenu(conv, sel, mensaje.nombrePerfil());
                case ELIGIENDO_DOCTOR -> manejarDoctor(conv, sel);
                case ELIGIENDO_FECHA -> manejarFecha(conv, sel);
                case ELIGIENDO_HORA -> manejarHora(conv, sel);
                case PIDIENDO_NOMBRE -> manejarNombre(conv, texto);
                case PIDIENDO_CI -> manejarCi(conv, texto);
                case PIDIENDO_MOTIVO -> manejarMotivo(conv, texto);
                case CONFIRMANDO -> manejarConfirmacion(conv, sel);
            }
        }

        conv.setActualizado(ahora);
        conversacionRepository.save(conv);
    }

    // ---------- Menú ----------

    private void enviarMenu(ConversacionWhatsapp conv, String nombrePerfil) {
        String saludo = nombrePerfil == null || nombrePerfil.isBlank() ? "¡Hola!" : "¡Hola, " + nombrePerfil + "!";
        List<Opcion> opciones = new ArrayList<>(List.of(
                new Opcion("AGENDAR", "Agendar turno"),
                new Opcion("MIS_TURNOS", "Mis turnos")));
        // Nadie lee este chat: "Hablar con alguien" solo tiene sentido si hay un teléfono al que derivar
        if (!telefonoContacto.isBlank()) {
            opciones.add(new Opcion("CONTACTO", "Hablar con alguien"));
        }
        opciones.add(new Opcion("SALIR", "No, gracias"));
        String texto = saludo + ". Bienvenido/a a *" + nombreConsultorio + "*.\n¿Qué querés hacer?";
        // WhatsApp admite hasta 3 botones; con más opciones se manda como lista
        if (opciones.size() > 3) {
            whatsapp.enviarLista(conv.getTelefono(), texto, "Ver opciones", opciones);
        } else {
            whatsapp.enviarBotones(conv.getTelefono(), texto, opciones);
        }
    }

    private void manejarMenu(ConversacionWhatsapp conv, String sel, String nombrePerfil) {
        if ("AGENDAR".equals(sel)) {
            iniciarAgenda(conv);
        } else if ("MIS_TURNOS".equals(sel)) {
            mostrarMisTurnos(conv);
        } else if ("CANCELAR_TURNO".equals(sel)) {
            elegirTurnoACancelar(conv);
        } else if (idConPrefijo(sel, "BAJA_") != null) {
            confirmarCancelacion(conv, idConPrefijo(sel, "BAJA_"));
        } else if (idConPrefijo(sel, "SI_BAJA_") != null) {
            cancelarTurno(conv, idConPrefijo(sel, "SI_BAJA_"));
        } else if ("NO_BAJA".equals(sel)) {
            whatsapp.enviarTexto(conv.getTelefono(), "Perfecto, tu turno sigue agendado." + PIE);
        } else if ("CONTACTO".equals(sel) && !telefonoContacto.isBlank()) {
            whatsapp.enviarTexto(conv.getTelefono(),
                    "Podés comunicarte con el consultorio al *" + telefonoContacto + "*." + PIE);
        } else if ("SALIR".equals(sel)) {
            whatsapp.enviarTexto(conv.getTelefono(),
                    "Perfecto. Cuando necesites un turno, escribí *menu*.");
        } else if (sel != null) {
            enviarMenu(conv, nombrePerfil);
        }
        // Texto libre en el menú (un "gracias", "ok"...): no se responde, para no insistir con el menú.
        // Vuelve a aparecer con "menu"/"hola" o pasados MINUTOS_EXPIRACION sin hablar.
    }

    private List<Cita> proximosTurnos(ConversacionWhatsapp conv) {
        return pacienteRepository.findFirstByWhatsapp(conv.getTelefono())
                .map(p -> citaRepository.findByPacienteIdAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
                        p.getId(), disponibilidad.ahora().toLocalDate()))
                .orElse(List.of());
    }

    private void mostrarMisTurnos(ConversacionWhatsapp conv) {
        List<Cita> citas = proximosTurnos(conv);
        if (citas.isEmpty()) {
            whatsapp.enviarTexto(conv.getTelefono(), "No encontré turnos próximos asociados a este número." + PIE);
            return;
        }
        StringBuilder sb = new StringBuilder("Tus próximos turnos:\n");
        for (Cita cita : citas) {
            sb.append("\n").append(fechaLarga(cita.getFecha()))
                    .append(" a las ").append(cita.getHora().format(HH_MM))
                    .append(" con ").append(cita.getUsuario().getName());
        }
        whatsapp.enviarBotones(conv.getTelefono(), sb + PIE,
                List.of(new Opcion("CANCELAR_TURNO", "Cancelar un turno")));
    }

    // ---------- Cancelar turno ----------
    // Sin estado nuevo: el id de la cita viaja en el id de la opción elegida, así no cambia el esquema.

    private void elegirTurnoACancelar(ConversacionWhatsapp conv) {
        List<Cita> citas = proximosTurnos(conv);
        if (citas.isEmpty()) {
            whatsapp.enviarTexto(conv.getTelefono(), "No encontré turnos próximos asociados a este número." + PIE);
            return;
        }
        List<Opcion> filas = citas.stream().limit(FILAS_LISTA)
                .map(c -> new Opcion("BAJA_" + c.getId(),
                        c.getFecha().format(DD_MM) + " " + c.getHora().format(HH_MM),
                        "con " + c.getUsuario().getName()))
                .toList();
        whatsapp.enviarLista(conv.getTelefono(), "¿Qué turno querés cancelar?" + PIE, "Ver turnos", filas);
    }

    private void confirmarCancelacion(ConversacionWhatsapp conv, Long citaId) {
        Cita cita = turnoPropio(conv, citaId);
        if (cita == null) {
            elegirTurnoACancelar(conv);
            return;
        }
        whatsapp.enviarBotones(conv.getTelefono(),
                "¿Cancelamos tu turno del *" + fechaLarga(cita.getFecha()) + "* a las "
                        + cita.getHora().format(HH_MM) + " con " + cita.getUsuario().getName() + "?",
                List.of(new Opcion("SI_BAJA_" + cita.getId(), "Sí, cancelar"),
                        new Opcion("NO_BAJA", "No, mantenerlo")));
    }

    private void cancelarTurno(ConversacionWhatsapp conv, Long citaId) {
        Cita cita = turnoPropio(conv, citaId);
        if (cita == null) {
            whatsapp.enviarTexto(conv.getTelefono(), "Ese turno ya no está agendado." + PIE);
            return;
        }
        citaService.eliminarCita(cita.getId());
        whatsapp.enviarTexto(conv.getTelefono(), "Listo, tu turno del *" + fechaLarga(cita.getFecha())
                + "* a las " + cita.getHora().format(HH_MM) + " quedó cancelado." + PIE);
    }

    /** La cita solo se puede cancelar si es un turno próximo del paciente de este número. */
    private Cita turnoPropio(ConversacionWhatsapp conv, Long citaId) {
        if (citaId == null) {
            return null;
        }
        return proximosTurnos(conv).stream().filter(c -> c.getId().equals(citaId)).findFirst().orElse(null);
    }

    // ---------- Doctor ----------

    private void iniciarAgenda(ConversacionWhatsapp conv) {
        List<Usuario> doctores = disponibilidad.doctoresConAgenda();
        if (doctores.isEmpty()) {
            whatsapp.enviarTexto(conv.getTelefono(),
                    "Por ahora no hay agenda disponible por WhatsApp. Escribinos y te ayudamos." + PIE);
            return;
        }
        if (doctores.size() == 1) {
            conv.setDoctorId(doctores.get(0).getId());
            mostrarFechas(conv);
            return;
        }
        List<Opcion> filas = doctores.stream().limit(FILAS_LISTA)
                .map(d -> new Opcion("DOC_" + d.getId(), d.getName()))
                .toList();
        whatsapp.enviarLista(conv.getTelefono(), "¿Con qué profesional querés atenderte?" + PIE, "Profesionales", filas);
        conv.setEstado(EstadoConversacion.ELIGIENDO_DOCTOR);
    }

    private void manejarDoctor(ConversacionWhatsapp conv, String sel) {
        Long id = idConPrefijo(sel, "DOC_");
        if (id == null || disponibilidad.doctoresConAgenda().stream().noneMatch(d -> d.getId().equals(id))) {
            iniciarAgenda(conv);
            return;
        }
        conv.setDoctorId(id);
        mostrarFechas(conv);
    }

    // ---------- Fecha ----------

    private void mostrarFechas(ConversacionWhatsapp conv) {
        List<LocalDate> fechas = disponibilidad.proximasFechasConTurnos(conv.getDoctorId(), FILAS_LISTA, DIAS_BUSQUEDA);
        if (fechas.isEmpty()) {
            whatsapp.enviarTexto(conv.getTelefono(),
                    "No hay turnos libres en los próximos " + DIAS_BUSQUEDA + " días. Escribinos y te ayudamos." + PIE);
            reiniciar(conv);
            return;
        }
        List<Opcion> filas = fechas.stream()
                .map(f -> {
                    int libres = disponibilidad.turnosLibres(conv.getDoctorId(), f).size();
                    return new Opcion("FECHA_" + f, diaSemana(f) + " " + f.format(DD_MM),
                            libres + (libres == 1 ? " turno libre" : " turnos libres"));
                })
                .toList();
        whatsapp.enviarLista(conv.getTelefono(), "Elegí el día del turno" + PIE, "Ver días", filas);
        conv.setEstado(EstadoConversacion.ELIGIENDO_FECHA);
    }

    private void manejarFecha(ConversacionWhatsapp conv, String sel) {
        if (sel == null || !sel.startsWith("FECHA_")) {
            mostrarFechas(conv);
            return;
        }
        try {
            conv.setFecha(LocalDate.parse(sel.substring("FECHA_".length())));
        } catch (RuntimeException e) {
            mostrarFechas(conv);
            return;
        }
        conv.setOffsetHoras(0);
        mostrarHoras(conv);
    }

    // ---------- Hora ----------

    private void mostrarHoras(ConversacionWhatsapp conv) {
        List<LocalTime> libres = disponibilidad.turnosLibres(conv.getDoctorId(), conv.getFecha());
        if (libres.isEmpty()) {
            whatsapp.enviarTexto(conv.getTelefono(), "Ese día ya no tiene turnos libres. Elegí otro");
            mostrarFechas(conv);
            return;
        }
        int offset = conv.getOffsetHoras() == null || conv.getOffsetHoras() >= libres.size() ? 0 : conv.getOffsetHoras();
        conv.setOffsetHoras(offset);
        List<LocalTime> restantes = libres.subList(offset, libres.size());

        List<Opcion> filas = new ArrayList<>();
        boolean hayMas = restantes.size() > FILAS_LISTA;
        for (LocalTime hora : restantes.subList(0, hayMas ? FILAS_LISTA - 1 : restantes.size())) {
            filas.add(new Opcion("HORA_" + hora.format(HH_MM), hora.format(HH_MM)));
        }
        if (hayMas) {
            filas.add(new Opcion("MAS_HORAS", "Ver más horarios"));
        }
        whatsapp.enviarLista(conv.getTelefono(),
                "Horarios libres para el *" + fechaLarga(conv.getFecha()) + "*" + PIE, "Ver horarios", filas);
        conv.setEstado(EstadoConversacion.ELIGIENDO_HORA);
    }

    private void manejarHora(ConversacionWhatsapp conv, String sel) {
        if ("MAS_HORAS".equals(sel)) {
            conv.setOffsetHoras(conv.getOffsetHoras() + FILAS_LISTA - 1);
            mostrarHoras(conv);
            return;
        }
        LocalTime hora;
        try {
            hora = sel != null && sel.startsWith("HORA_") ? LocalTime.parse(sel.substring("HORA_".length())) : null;
        } catch (RuntimeException e) {
            hora = null;
        }
        if (hora == null) {
            mostrarHoras(conv);
            return;
        }
        if (!disponibilidad.estaLibre(conv.getDoctorId(), conv.getFecha(), hora)) {
            whatsapp.enviarTexto(conv.getTelefono(), "Ese horario se acaba de ocupar. Elegí otro");
            conv.setOffsetHoras(0);
            mostrarHoras(conv);
            return;
        }
        conv.setHora(hora);

        // Si ya se cargaron los datos (ej: se volvió a elegir hora porque se ocupó), se va directo a confirmar
        if (conv.getMotivo() != null) {
            pedirConfirmacion(conv);
            return;
        }
        Optional<Paciente> conocido = pacienteRepository.findFirstByWhatsapp(conv.getTelefono());
        if (conocido.isPresent()) {
            conv.setPacienteId(conocido.get().getId());
            conv.setNombre(conocido.get().getName());
            pedirMotivo(conv);
            return;
        }
        whatsapp.enviarTexto(conv.getTelefono(),
                "Para agendarte necesito unos datos\n\nEscribí tu *nombre y apellido*:");
        conv.setEstado(EstadoConversacion.PIDIENDO_NOMBRE);
    }

    // ---------- Datos del paciente ----------

    private void manejarNombre(ConversacionWhatsapp conv, String texto) {
        String limpio = texto.replaceAll("\\s+", " ").trim();
        int espacio = limpio.indexOf(' ');
        if (espacio < 1 || limpio.length() > 100 || !limpio.matches("[\\p{L} '.-]+")) {
            whatsapp.enviarTexto(conv.getTelefono(), "Escribí tu nombre y apellido, por ejemplo: *Juan Pérez*");
            return;
        }
        conv.setNombre(limpio.substring(0, espacio));
        conv.setApellido(limpio.substring(espacio + 1));
        whatsapp.enviarTexto(conv.getTelefono(), "Gracias, " + conv.getNombre()
                + ". Ahora escribí tu *cédula* (solo números, sin puntos ni guiones):");
        conv.setEstado(EstadoConversacion.PIDIENDO_CI);
    }

    private void manejarCi(ConversacionWhatsapp conv, String texto) {
        String digitos = texto.replaceAll("[.\\-\\s]", "");
        if (!digitos.matches("\\d{6,12}")) {
            whatsapp.enviarTexto(conv.getTelefono(), "La cédula tiene que tener solo números, por ejemplo: *12345678*");
            return;
        }
        conv.setCi(Long.parseLong(digitos));
        // Paciente ya registrado en el consultorio: se usa su ficha sin modificarla
        pacienteRepository.findByCI(conv.getCi()).ifPresent(p -> conv.setPacienteId(p.getId()));
        pedirMotivo(conv);
    }

    private void pedirMotivo(ConversacionWhatsapp conv) {
        whatsapp.enviarTexto(conv.getTelefono(),
                "Contanos brevemente el *motivo* de la consulta (ej: control, dolor de muela, limpieza):");
        conv.setEstado(EstadoConversacion.PIDIENDO_MOTIVO);
    }

    private void manejarMotivo(ConversacionWhatsapp conv, String texto) {
        if (texto.length() < 2 || texto.length() > 200) {
            whatsapp.enviarTexto(conv.getTelefono(), "Escribí el motivo en pocas palabras (hasta 200 caracteres).");
            return;
        }
        conv.setMotivo(texto);
        pedirConfirmacion(conv);
    }

    // ---------- Confirmación ----------

    private void pedirConfirmacion(ConversacionWhatsapp conv) {
        String doctor = usuarioRepository.findById(conv.getDoctorId()).map(Usuario::getName).orElse("");
        whatsapp.enviarBotones(conv.getTelefono(),
                "Revisá los datos del turno:\n\n"
                        + "Fecha: " + fechaLarga(conv.getFecha()) + "\n"
                        + "Hora: " + conv.getHora().format(HH_MM) + "\n"
                        + "Profesional: " + doctor + "\n"
                        + "Motivo: " + conv.getMotivo() + "\n\n¿Confirmamos?",
                List.of(new Opcion("CONFIRMAR", "Confirmar"), new Opcion("CANCELAR", "Cancelar")));
        conv.setEstado(EstadoConversacion.CONFIRMANDO);
    }

    private void manejarConfirmacion(ConversacionWhatsapp conv, String sel) {
        if ("CANCELAR".equals(sel)) {
            whatsapp.enviarTexto(conv.getTelefono(), "Listo, no se agendó ningún turno." + PIE);
            reiniciar(conv);
            return;
        }
        if (!"CONFIRMAR".equals(sel)) {
            pedirConfirmacion(conv);
            return;
        }
        if (!disponibilidad.estaLibre(conv.getDoctorId(), conv.getFecha(), conv.getHora())) {
            whatsapp.enviarTexto(conv.getTelefono(), "Ese horario se acaba de ocupar. Elegí otro");
            conv.setOffsetHoras(0);
            mostrarHoras(conv);
            return;
        }
        Usuario doctor = usuarioRepository.findById(conv.getDoctorId()).orElse(null);
        if (doctor == null) {
            whatsapp.enviarTexto(conv.getTelefono(), "No pudimos agendar el turno. Escribinos y te ayudamos." + PIE);
            reiniciar(conv);
            return;
        }

        Cita cita = new Cita();
        cita.setPaciente(obtenerOCrearPaciente(conv));
        cita.setUsuario(doctor);
        cita.setFecha(conv.getFecha());
        cita.setHora(conv.getHora());
        cita.setMotivo(conv.getMotivo());
        cita.setOrigen(OrigenCita.WHATSAPP);
        citaRepository.save(cita);

        whatsapp.enviarTexto(conv.getTelefono(),
                "Listo" + (conv.getNombre() != null ? ", " + conv.getNombre() : "") + ". Tu turno quedó agendado:\n\n"
                        + "Fecha: " + fechaLarga(conv.getFecha()) + "\n"
                        + "Hora: " + conv.getHora().format(HH_MM) + "\n"
                        + "Profesional: " + doctor.getName() + "\n\n"
                        + "Si necesitás cancelarlo, escribí *menu* y entrá a *Mis turnos*. ¡Te esperamos!");
        reiniciar(conv);
    }

    private Paciente obtenerOCrearPaciente(ConversacionWhatsapp conv) {
        if (conv.getPacienteId() != null) {
            Optional<Paciente> existente = pacienteRepository.findById(conv.getPacienteId());
            if (existente.isPresent()) {
                return existente.get();
            }
        }
        if (conv.getCi() != null) {
            Optional<Paciente> porCi = pacienteRepository.findByCI(conv.getCi());
            if (porCi.isPresent()) {
                return porCi.get();
            }
        }
        Paciente paciente = new Paciente();
        paciente.setName(conv.getNombre());
        paciente.setLastname(conv.getApellido());
        paciente.setCI(conv.getCi());
        paciente.setWhatsapp(conv.getTelefono());
        return pacienteRepository.save(paciente);
    }

    // ---------- Utilidades ----------

    private void reiniciar(ConversacionWhatsapp conv) {
        conv.setEstado(EstadoConversacion.MENU);
        conv.setDoctorId(null);
        conv.setFecha(null);
        conv.setHora(null);
        conv.setOffsetHoras(null);
        conv.setNombre(null);
        conv.setApellido(null);
        conv.setCi(null);
        conv.setMotivo(null);
        conv.setPacienteId(null);
    }

    private static Long idConPrefijo(String sel, String prefijo) {
        if (sel == null || !sel.startsWith(prefijo)) {
            return null;
        }
        try {
            return Long.parseLong(sel.substring(prefijo.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String diaSemana(LocalDate fecha) {
        String dia = fecha.getDayOfWeek().getDisplayName(TextStyle.FULL, ES);
        return Character.toUpperCase(dia.charAt(0)) + dia.substring(1);
    }

    private static String fechaLarga(LocalDate fecha) {
        return diaSemana(fecha) + " " + fecha.format(DD_MM_YYYY);
    }
}
