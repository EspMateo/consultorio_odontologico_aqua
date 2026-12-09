package com.consultorio.odontologia.service;

import com.consultorio.odontologia.dto.FichaEndodonciaDTO;
import com.consultorio.odontologia.entity.FichaEndodoncia;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FichaEndodonciaServiceTest {

    private final FichaEndodonciaService service = new FichaEndodonciaService();

    private FichaEndodonciaDTO datos(Integer diente, List<String> motivos) {
        FichaEndodonciaDTO dto = new FichaEndodonciaDTO();
        dto.setDiente(diente);
        dto.setMotivos(motivos);
        return dto;
    }

    @Test
    void dientesFdiValidos() {
        assertTrue(FichaEndodonciaService.dienteValido(11));
        assertTrue(FichaEndodonciaService.dienteValido(48));
        assertTrue(FichaEndodonciaService.dienteValido(55));
        assertTrue(FichaEndodonciaService.dienteValido(85));
        assertFalse(FichaEndodonciaService.dienteValido(19));
        assertFalse(FichaEndodonciaService.dienteValido(56));
        assertFalse(FichaEndodonciaService.dienteValido(90));
        assertFalse(FichaEndodonciaService.dienteValido(null));
    }

    @Test
    void guardaOpcionesYDolor() {
        FichaEndodonciaDTO dto = datos(36, List.of("DOLOR", "CARIES"));
        dto.setDolorTipo("LOCALIZADO");
        dto.setDolorZona("  molar inferior izquierdo ");
        dto.setDolorProvocado("PERSISTE");
        dto.setDolorEspontaneo("CONTINUO");
        dto.setSensibilidad(List.of("FRIO", "MASTICACION"));
        dto.setTumefaccion(List.of("NO_PRESENTA"));

        FichaEndodoncia ficha = new FichaEndodoncia();
        service.aplicar(ficha, dto);

        assertEquals(36, ficha.getDiente());
        assertEquals("DOLOR,CARIES", ficha.getMotivos());
        assertEquals("LOCALIZADO", ficha.getDolorTipo());
        assertEquals("molar inferior izquierdo", ficha.getDolorZona());
        assertEquals("PERSISTE", ficha.getDolorProvocado());
        assertEquals("CONTINUO", ficha.getDolorEspontaneo());
        assertEquals("FRIO,MASTICACION", ficha.getSensibilidad());
        assertEquals("NO_PRESENTA", ficha.getTumefaccion());
        assertNotNull(ficha.getFechaActualizacion());
    }

    @Test
    void sinDolorSeLimpianLosDatosDelDolor() {
        FichaEndodonciaDTO dto = datos(11, List.of("ESTETICA"));
        dto.setDolorTipo("DIFUSO");
        dto.setDolorZona("algo");
        dto.setDolorProvocado("PERSISTE");

        FichaEndodoncia ficha = new FichaEndodoncia();
        service.aplicar(ficha, dto);

        assertNull(ficha.getDolorTipo());
        assertNull(ficha.getDolorZona());
        assertNull(ficha.getDolorProvocado());
        assertNull(ficha.getSensibilidad());
    }

    @Test
    void validaciones() {
        FichaEndodoncia ficha = new FichaEndodoncia();
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, datos(null, List.of("DOLOR"))));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, datos(21, List.of())));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, datos(21, List.of("INVENTADO"))));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, datos(21, List.of("OTROS"))));

        FichaEndodonciaDTO tumefaccion = datos(21, List.of("CARIES"));
        tumefaccion.setTumefaccion(List.of("NO_PRESENTA", "FACIAL"));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, tumefaccion));
    }

    @Test
    void examenesYMovilidad() {
        FichaEndodonciaDTO dto = datos(21, List.of("TRAUMATISMO"));
        dto.setExamenClinico(List.of("FRACTURADO", "OTRO"));
        dto.setExamenClinicoOtro("borde incisal");
        dto.setMovilidad(true);
        dto.setMovilidadGrado(2);
        dto.setPalpacionBolsa(List.of("PALPACION"));
        dto.setPercusion(List.of("VERTICAL", "HORIZONTAL"));
        dto.setTestFrio("PERSISTE");
        dto.setTestCalor("ALIVIA");
        dto.setTestsPulpares(List.of("MORDIDA", "ELECTRICO"));
        dto.setCamaraPulpar(List.of("AMPLIA"));

        FichaEndodoncia ficha = new FichaEndodoncia();
        service.aplicar(ficha, dto);

        assertEquals("FRACTURADO,OTRO", ficha.getExamenClinico());
        assertEquals("borde incisal", ficha.getExamenClinicoOtro());
        assertTrue(ficha.getMovilidad());
        assertEquals(2, ficha.getMovilidadGrado());
        assertEquals("PALPACION", ficha.getPalpacionBolsa());
        assertEquals("VERTICAL,HORIZONTAL", ficha.getPercusion());
        assertEquals("PERSISTE", ficha.getTestFrio());
        assertEquals("ALIVIA", ficha.getTestCalor());
        assertEquals("MORDIDA,ELECTRICO", ficha.getTestsPulpares());
        assertEquals("AMPLIA", ficha.getCamaraPulpar());

        // Sin movilidad se descarta el grado
        dto.setMovilidad(false);
        service.aplicar(ficha, dto);
        assertNull(ficha.getMovilidadGrado());
    }

    @Test
    void validacionesDeExamenes() {
        FichaEndodoncia ficha = new FichaEndodoncia();

        FichaEndodonciaDTO sinGrado = datos(21, List.of("CARIES"));
        sinGrado.setMovilidad(true);
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, sinGrado));
        sinGrado.setMovilidadGrado(4);
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, sinGrado));

        FichaEndodonciaDTO normalConHallazgo = datos(21, List.of("CARIES"));
        normalConHallazgo.setExamenClinico(List.of("NORMAL", "CARIES"));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, normalConHallazgo));

        FichaEndodonciaDTO otroSinTexto = datos(21, List.of("CARIES"));
        otroSinTexto.setExamenClinico(List.of("OTRO"));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, otroSinTexto));

        FichaEndodonciaDTO termico = datos(21, List.of("CARIES"));
        termico.setTestFrio("TIBIO");
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, termico));
    }

    @Test
    void examenRadiograficoYTejidos() {
        FichaEndodonciaDTO dto = datos(36, List.of("CARIES"));
        dto.setRadiograficoItems(List.of(
                new FichaEndodonciaDTO.ItemRadiografico("Conducto mesial", "curvo"),
                new FichaEndodonciaDTO.ItemRadiografico("  ", " "),
                new FichaEndodonciaDTO.ItemRadiografico("Conducto distal", null)));
        dto.setTejidosPerirradiculares(List.of("ENSANCHE_LIGAMENTO", "OTROS"));
        dto.setTejidosPerirradicularesOtro("lesión apical");

        FichaEndodoncia ficha = new FichaEndodoncia();
        service.aplicar(ficha, dto);

        List<FichaEndodonciaDTO.ItemRadiografico> items =
                com.consultorio.odontologia.service.util.DTOConverter.itemsRadiograficos(ficha.getRadiograficoItems());
        assertEquals(2, items.size());
        assertEquals("Conducto mesial", items.get(0).getNombre());
        assertEquals("curvo", items.get(0).getDescripcion());
        assertNull(items.get(1).getDescripcion());
        assertEquals("ENSANCHE_LIGAMENTO,OTROS", ficha.getTejidosPerirradiculares());
        assertEquals("lesión apical", ficha.getTejidosPerirradicularesOtro());

        FichaEndodonciaDTO normalConOtro = datos(36, List.of("CARIES"));
        normalConOtro.setTejidosPerirradiculares(List.of("NORMAL", "ENSANCHE_LIGAMENTO"));
        assertThrows(ErrorNegocio.class, () -> service.aplicar(ficha, normalConOtro));
    }
}
