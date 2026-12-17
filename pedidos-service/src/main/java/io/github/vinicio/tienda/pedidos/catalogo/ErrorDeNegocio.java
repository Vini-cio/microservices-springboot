package io.github.vinicio.tienda.pedidos.catalogo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * Error causado por los datos del pedido (no por un fallo técnico). El circuit breaker
 * los ignora: que un producto no tenga stock no significa que el catálogo esté caído.
 */
public class ErrorDeNegocio extends ErrorResponseException {

	public ErrorDeNegocio(HttpStatus estado, String titulo, String detalle) {
		super(estado, problema(estado, titulo, detalle), null);
	}

	private static ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
		problema.setTitle(titulo);
		return problema;
	}

	public static ErrorDeNegocio productoInexistente(Long id) {
		ErrorDeNegocio error = new ErrorDeNegocio(HttpStatus.UNPROCESSABLE_CONTENT, "Producto inexistente",
				"El producto " + id + " no existe en el catálogo");
		error.getBody().setProperty("productoId", id);
		return error;
	}

	public static ErrorDeNegocio stockInsuficiente(Long id, String detalle) {
		ErrorDeNegocio error = new ErrorDeNegocio(HttpStatus.CONFLICT, "Stock insuficiente",
				detalle != null ? detalle : "No hay stock suficiente del producto " + id);
		error.getBody().setProperty("productoId", id);
		return error;
	}
}
