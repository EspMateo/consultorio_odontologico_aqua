package com.consultorio.odontologia.controller;

import com.consultorio.odontologia.dto.AnexoPacienteDTO;
import com.consultorio.odontologia.entity.AnexoPaciente;
import com.consultorio.odontologia.service.AnexoPacienteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Anexos (archivos) de la historia clínica de un paciente. */
@RestController
@RequestMapping("/api/anexos")
public class AnexoPacienteController {

    @Autowired
    private AnexoPacienteService anexoService;

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<AnexoPacienteDTO>> listar(@PathVariable Long pacienteId,
                                                         @RequestParam(required = false) String categoria) {
        return ResponseEntity.ok(anexoService.listar(pacienteId, categoria));
    }

    @PostMapping(value = "/paciente/{pacienteId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnexoPacienteDTO> subir(@PathVariable Long pacienteId,
                                                  @RequestParam("archivo") MultipartFile archivo,
                                                  @RequestParam(value = "descripcion", required = false) String descripcion,
                                                  @RequestParam(value = "categoria", required = false) String categoria) {
        return ResponseEntity.ok(anexoService.subir(pacienteId, archivo, descripcion, categoria));
    }

    // ?descargar=true lo baja como adjunto; si no, se muestra en el navegador
    @GetMapping("/{id}/archivo")
    public ResponseEntity<byte[]> archivo(@PathVariable Long id,
                                          @RequestParam(defaultValue = "false") boolean descargar) {
        AnexoPaciente anexo = anexoService.obtenerConContenido(id);
        ContentDisposition disposicion = (descargar ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(anexo.getNombreArchivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(anexo.getTipoContenido()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(anexo.getContenido());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        anexoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
