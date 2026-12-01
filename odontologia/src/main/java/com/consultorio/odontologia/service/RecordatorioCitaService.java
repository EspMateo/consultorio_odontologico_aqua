package com.consultorio.odontologia.service;

import com.consultorio.odontologia.entity.Cita;
import com.consultorio.odontologia.entity.Paciente;
import com.consultorio.odontologia.repository.CitaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Recordatorio de cita por WhatsApp ~24 h antes.
 *
 * Es un mensaje que inicia el consultorio, así que WhatsApp exige una plantilla
 * aprobada por Meta (app.whatsapp.plantilla-recordatorio). Cada cita se recuerda
 * una sola vez (recordatorioEnviado); si se mueve de fecha/hora se vuelve a recordar.
 */
@Service
public class RecordatorioCitaService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioCitaService.class);
    private static final DateTimeFormatter FORMATO_DIA =
            DateTimeFormatter.ofPattern("EEEE dd/MM", Locale.forLanguageTag("es-UY"));

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private WhatsappClient whatsappClient;

    @Value("${app.recordatorios.habilitados:true}")
    private boolean habilitados;

    @Value("${app.recordatorios.horas-antes:24}")
    private int horasAntes;

    // No se recuerda una cita que empieza en menos de esto (ya no tiene sentido)
    @Value("${app.recordatorios.minimo-minutos-antes:60}")
    private int minimoMinutosAntes;

    @Value("${app.whatsapp.plantilla-recordatorio:recordatorio_cita}")
    private String plantilla;

    @Value("${app.whatsapp.plantilla-idioma:es}")
    private String idiomaPlantilla;

    @Value("${app.whatsapp.nombre-consultorio:Consultorio Odontológico AQUA}")
    private String nombreConsultorio;

    @Value("${app.zona-horaria:America/Montevideo}")
    private String zonaHoraria;

    @Scheduled(fixedDelayString = "${app.recordatorios.intervalo-ms:600000}", initialDelay = 60_000)
    @Transactional
    public void enviarPendientes() {
        if (!habilitados) return;
        LocalDateTime ahora = LocalDateTime.now(ZoneId.of(zonaHoraria));
        LocalDateTime desde = ahora.plusMinutes(minimoMinutosAntes);
        LocalDateTime hasta = ahora.plusHours(horasAntes);

        List<Cita> citas = citaRepository.findByFechaBetween(desde.toLocalDate(), hasta.toLocalDate());
        for (Cita cita : citas) {
            if (Boolean.TRUE.equals(cita.getRecordatorioEnviado())) continue;
            LocalDateTime inicio = LocalDateTime.of(cita.getFecha(), cita.getHora());
            if (inicio.isBefore(desde) || inicio.isAfter(hasta)) continue;

            String telefono = telefonoWhatsapp(cita.getPaciente());
            if (telefono == null) continue;

            boolean ok = whatsappClient.enviarPlantilla(telefono, plantilla, idiomaPlantilla, List.of(
                    nombrePaciente(cita.getPaciente()),
                    nombreConsultorio,
                    inicio.format(FORMATO_DIA),
                    cita.getHora().toString().substring(0, 5)));
            if (ok) {
                cita.setRecordatorioEnviado(true);
                citaRepository.save(cita);
                log.info("Recordatorio enviado: cita {} ({})", cita.getId(), inicio);
            }
        }
    }

    private static String nombrePaciente(Paciente paciente) {
        String nombre = paciente.getName() == null ? "" : paciente.getName().trim();
        return nombre.isEmpty() ? "paciente" : nombre;
    }

    /**
     * Número en formato internacional sin "+". Usa el WhatsApp con el que el
     * paciente habló con el bot; si no, su celular uruguayo (09XXXXXXX).
     * Devuelve null si no hay un celular usable.
     */
    static String telefonoWhatsapp(Paciente paciente) {
        String wa = paciente.getWhatsapp();
        if (wa != null && wa.replaceAll("\\D", "").length() >= 10) {
            return wa.replaceAll("\\D", "");
        }
        String tel = String.valueOf(paciente.getTelephone());
        if (tel.startsWith("598") && tel.length() == 11) return tel;
        if (tel.startsWith("9") && tel.length() == 8) return "598" + tel; // 09X XXX XXX sin el 0
        return null;
    }
}
