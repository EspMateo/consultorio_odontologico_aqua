package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.FichaOrtodonciaDTO;
import com.consultorio.odontologia.entity.FichaOrtodoncia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FichaOrtodonciaServiceTest {

    private final FichaOrtodonciaService service = new FichaOrtodonciaService();

    @Test
    void guardaTextosLimpiosYVaciosComoNull() {
        FichaOrtodonciaDTO datos = new FichaOrtodonciaDTO();
        datos.setTipoBrackets("  Metálicos autoligado ");
        datos.setAlineacionArco("NiTi 0.014");
        datos.setContenciones("   ");
        FichaOrtodoncia ficha = new FichaOrtodoncia();
        ficha.setPreparacion("anterior");

        service.aplicar(ficha, datos);

        assertEquals("Metálicos autoligado", ficha.getTipoBrackets());
        assertEquals("NiTi 0.014", ficha.getAlineacionArco());
        assertNull(ficha.getContenciones());
        assertNull(ficha.getPreparacion(), "un campo que no viene se borra");
    }

    @Test
    void rechazaTextoDemasiadoLargo() {
        FichaOrtodonciaDTO datos = new FichaOrtodonciaDTO();
        datos.setArcos("a".repeat(FichaOrtodonciaService.MAXIMO_TEXTO + 1));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(new FichaOrtodoncia(), datos));
    }

    @Test
    void categoriasDeAnexos() {
        assertNull(AnexoPacienteService.validarCategoria(null));
        assertNull(AnexoPacienteService.validarCategoria(" "));
        assertEquals("ORTODONCIA_FOTOS", AnexoPacienteService.validarCategoria("ORTODONCIA_FOTOS"));
        assertThrows(ErrorNegocio.class, () -> AnexoPacienteService.validarCategoria("OTRA"));
    }
}
