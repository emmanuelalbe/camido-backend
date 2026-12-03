package com.camido.backend.institucion;

public enum DiaSemana {
	LUNES(1),
	MARTES(2),
	MIERCOLES(3),
	JUEVES(4),
	VIERNES(5),
	SABADO(6),
	DOMINGO(7);

	private final int valor;

	DiaSemana(int valor) {
		this.valor = valor;
	}

	public int getValor() {
		return valor;
	}

	public static DiaSemana desdeValor(int valor) {
		for (DiaSemana dia : values()) {
			if (dia.valor == valor) {
				return dia;
			}
		}
		throw new SedeDatosInvalidosException();
	}
}