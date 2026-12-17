package io.github.vinicio.tienda.pedidos.pedido;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class PedidoNoEncontradoException extends ErrorResponseException {

	public PedidoNoEncontradoException(Long id) {
		super(HttpStatus.NOT_FOUND, problema(id), null);
	}

	private static ProblemDetail problema(Long id) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No existe el pedido " + id);
		problema.setTitle("Pedido no encontrado");
		return problema;
	}
}
