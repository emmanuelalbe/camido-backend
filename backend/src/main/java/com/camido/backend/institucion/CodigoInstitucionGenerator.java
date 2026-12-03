package com.camido.backend.institucion;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;

final class CodigoInstitucionGenerator {

	private static final SecureRandom RANDOM = new SecureRandom();
	private static final char[] ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

	private CodigoInstitucionGenerator() {
	}

	static String generar(String nombre) {
		String base = Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toUpperCase(Locale.ROOT)
				.replaceAll("[^A-Z0-9]+", "-")
				.replaceAll("^-+|-+$", "");
		if (base.isBlank()) {
			base = "INST";
		}
		if (base.length() > 40) {
			base = base.substring(0, 40).replaceAll("-+$", "");
			if (base.isBlank()) {
				base = "INST";
			}
		}
		return base + "-" + sufijo();
	}

	private static String sufijo() {
		char[] chars = new char[4];
		for (int i = 0; i < chars.length; i++) {
			chars[i] = ALFABETO[RANDOM.nextInt(ALFABETO.length)];
		}
		return new String(chars);
	}
}
