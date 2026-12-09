package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.dto.AnexoPacienteDTO;
import com.consultorio.odontologia.entity.AnexoPaciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AnexoPacienteRepository extends JpaRepository<AnexoPaciente, Long> {

    // Listado sin traer el contenido de los archivos
    @Query("SELECT new com.consultorio.odontologia.dto.AnexoPacienteDTO(a.id, a.paciente.id, a.nombreArchivo, "
            + "a.tipoContenido, a.tamanioBytes, a.descripcion, a.fechaSubida, u.name) "
            + "FROM AnexoPaciente a LEFT JOIN a.usuario u WHERE a.paciente.id = :pacienteId "
            + "AND ((:categoria IS NULL AND a.categoria IS NULL) OR a.categoria = :categoria) ORDER BY a.fechaSubida DESC")
    List<AnexoPacienteDTO> listarPorPaciente(Long pacienteId, String categoria);

    @Query("SELECT new com.consultorio.odontologia.dto.AnexoPacienteDTO(a.id, a.paciente.id, a.nombreArchivo, "
            + "a.tipoContenido, a.tamanioBytes, a.descripcion, a.fechaSubida, u.name) "
            + "FROM AnexoPaciente a LEFT JOIN a.usuario u WHERE a.id = :id")
    Optional<AnexoPacienteDTO> buscarDatos(Long id);
}
