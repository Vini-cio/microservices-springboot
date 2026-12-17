package io.github.vinicio.tienda.pedidos.catalogo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Cliente HTTP del catálogo. La URL {@code http://catalogo-service} no es un host real:
 * el balanceador la resuelve con las instancias registradas en Eureka.
 * Todas las llamadas pasan por el circuit breaker "catalogo".
 */
@Component
public class CatalogoClient {

	private final RestClient http;
	private final CircuitBreaker circuito;

	public CatalogoClient(RestClient.Builder builder, CircuitBreakerFactory<?, ?> circuitos,
			@Value("${catalogo.url:http://catalogo-service}") String url) {
		this.http = builder.baseUrl(url).build();
		this.circuito = circuitos.create("catalogo");
	}

	/** Reserva stock y devuelve el producto con su precio actual. */
	public ProductoCatalogo reservar(Long productoId, int cantidad) {
		return llamar(productoId, () -> http.post()
				.uri("/productos/{id}/reservas", productoId)
				.body(Map.of("cantidad", cantidad))
				.retrieve()
				.body(ProductoCatalogo.class));
	}

	/** Devuelve al catálogo stock que se había reservado. */
	public void liberar(Long productoId, int cantidad) {
		llamar(productoId, () -> http.post()
				.uri("/productos/{id}/liberaciones", productoId)
				.body(Map.of("cantidad", cantidad))
				.retrieve()
				.toBodilessEntity());
	}

	private <T> T llamar(Long productoId, Supplier<T> peticion) {
		return circuito.run(() -> traducirErrores(productoId, peticion), fallo -> {
			if (fallo instanceof ErrorDeNegocio negocio) {
				throw negocio;
			}
			throw new CatalogoNoDisponibleException(fallo);
		});
	}

	private <T> T traducirErrores(Long productoId, Supplier<T> peticion) {
		try {
			return peticion.get();
		} catch (RestClientResponseException e) {
			if (e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
				throw ErrorDeNegocio.productoInexistente(productoId);
			}
			if (e.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)) {
				ProblemDetail detalle = e.getResponseBodyAs(ProblemDetail.class);
				throw ErrorDeNegocio.stockInsuficiente(productoId, detalle != null ? detalle.getDetail() : null);
			}
			throw e;
		}
	}
}
