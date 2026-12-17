package io.github.vinicio.tienda.pedidos.catalogo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class CatalogoNoDisponibleException extends ErrorResponseException {

	public CatalogoNoDisponibleException(Throwable causa) {
		super(HttpStatus.SERVICE_UNAVAILABLE, problema(), causa);
		getHeaders().set("Retry-After", "10");
	}

	private static ProblemDetail problema() {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
				"El catálogo no responde. No se ha cobrado ni reservado nada: inténtalo de nuevo en unos segundos.");
		problema.setTitle("Catálogo no disponible");
		return problema;
	}
}
