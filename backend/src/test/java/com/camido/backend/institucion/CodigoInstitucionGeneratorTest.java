package com.camido.backend.institucion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CodigoInstitucionGeneratorTest {

	@Test
	void generaCodigoConBaseDelNombreYSufijo() {
		String codigo = CodigoInstitucionGenerator.generar("Academia Ñandú Norte");
		assertTrue(codigo.matches("^ACADEMIA-NANDU-NORTE-[A-Z0-9]{4}$"), codigo);
	}

	@Test
	void usaPrefijoPorDefectoSiElNombreNoAportaAlfanumericos() {
		String codigo = CodigoInstitucionGenerator.generar("***");
		assertTrue(codigo.matches("^INST-[A-Z0-9]{4}$"), codigo);
	}
}
