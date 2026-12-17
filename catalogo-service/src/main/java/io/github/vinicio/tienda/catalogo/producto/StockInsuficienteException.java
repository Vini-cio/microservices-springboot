package io.github.vinicio.tienda.catalogo.producto;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class StockInsuficienteException extends ErrorResponseException {

	public StockInsuficienteException(Producto producto, int solicitado) {
		super(HttpStatus.CONFLICT, detalle(producto, solicitado), null);
	}

	private static ProblemDetail detalle(Producto producto, int solicitado) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Stock insuficiente para \"" + producto.getNombre() + "\": quedan " + producto.getStock()
						+ " y se pidieron " + solicitado);
		problema.setTitle("Stock insuficiente");
		problema.setProperty("productoId", producto.getId());
		problema.setProperty("disponible", producto.getStock());
		problema.setProperty("solicitado", solicitado);
		return problema;
	}
}
