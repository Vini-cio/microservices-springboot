package io.github.vinicio.tienda.catalogo.producto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ProductoNoEncontradoException extends ErrorResponseException {

	public ProductoNoEncontradoException(Long id) {
		super(HttpStatus.NOT_FOUND, detalle(id), null);
	}

	private static ProblemDetail detalle(Long id) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No existe el producto " + id);
		problema.setTitle("Producto no encontrado");
		problema.setProperty("productoId", id);
		return problema;
	}
}
