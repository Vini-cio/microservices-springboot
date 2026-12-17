package io.github.vinicio.tienda.catalogo.producto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ProductoDuplicadoException extends ErrorResponseException {

	public ProductoDuplicadoException(String nombre) {
		super(HttpStatus.CONFLICT, problema(nombre), null);
	}

	private static ProblemDetail problema(String nombre) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Ya existe un producto llamado \"" + nombre + "\"");
		problema.setTitle("Producto duplicado");
		return problema;
	}
}
