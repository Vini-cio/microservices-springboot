package io.github.vinicio.tienda.pedidos;

import io.github.vinicio.tienda.pedidos.catalogo.CatalogoClient;
import io.github.vinicio.tienda.pedidos.catalogo.CatalogoNoDisponibleException;
import io.github.vinicio.tienda.pedidos.catalogo.ErrorDeNegocio;
import io.github.vinicio.tienda.pedidos.catalogo.ProductoCatalogo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Cliente real con el circuit breaker real; solo el catálogo está simulado. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CatalogoClientTest {

	@Autowired
	CircuitBreakerFactory<?, ?> circuitos;

	MockRestServiceServer catalogoSimulado;
	CatalogoClient cliente;

	@BeforeEach
	void preparar() {
		RestClient.Builder builder = RestClient.builder();
		catalogoSimulado = MockRestServiceServer.bindTo(builder).build();
		cliente = new CatalogoClient(builder, circuitos, "http://catalogo");
	}

	@Test
	void reservaYDevuelveElProducto() {
		catalogoSimulado.expect(requestTo("http://catalogo/productos/1/reservas"))
				.andExpect(content().json("{\"cantidad\": 2}"))
				.andRespond(withSuccess("""
						{"id": 1, "nombre": "Teclado", "precio": 79.90, "stock": 23}
						""", MediaType.APPLICATION_JSON));

		ProductoCatalogo producto = cliente.reservar(1L, 2);

		assertThat(producto.nombre()).isEqualTo("Teclado");
		assertThat(producto.precio()).isEqualByComparingTo("79.90");
	}

	@Test
	void conservaElMotivoCuandoFaltaStock() {
		catalogoSimulado.expect(requestTo("http://catalogo/productos/5/reservas"))
				.andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_PROBLEM_JSON).body("""
						{"title": "Stock insuficiente", "status": 409, "detail": "Quedan 3 y se pidieron 9"}
						"""));

		assertThatThrownBy(() -> cliente.reservar(5L, 9))
				.isInstanceOf(ErrorDeNegocio.class)
				.satisfies(e -> assertThat(((ErrorDeNegocio) e).getBody().getDetail()).isEqualTo("Quedan 3 y se pidieron 9"));
	}

	@Test
	void unProductoQueNoExisteEsUnErrorDeNegocio() {
		catalogoSimulado.expect(requestTo("http://catalogo/productos/99/reservas"))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));

		assertThatThrownBy(() -> cliente.reservar(99L, 1))
				.isInstanceOf(ErrorDeNegocio.class)
				.satisfies(e -> assertThat(((ErrorDeNegocio) e).getStatusCode().value()).isEqualTo(422));
	}

	@Test
	void trasVariosFallosElCircuitoSeAbreYYaNoLlamaAlCatalogo() {
		// solo se esperan 4 llamadas: la quinta la corta el circuito sin salir del servicio
		catalogoSimulado.expect(ExpectedCount.times(4), requestTo("http://catalogo/productos/1/reservas"))
				.andRespond(withServerError());

		for (int i = 0; i < 5; i++) {
			assertThatThrownBy(() -> cliente.reservar(1L, 1)).isInstanceOf(CatalogoNoDisponibleException.class);
		}
		catalogoSimulado.verify();
	}

	@Test
	void losErroresDeNegocioNoAbrenElCircuito() {
		catalogoSimulado.expect(ExpectedCount.times(6), requestTo("http://catalogo/productos/5/reservas"))
				.andRespond(withStatus(HttpStatus.CONFLICT));

		for (int i = 0; i < 6; i++) {
			assertThatThrownBy(() -> cliente.reservar(5L, 9)).isInstanceOf(ErrorDeNegocio.class);
		}
		catalogoSimulado.verify();
	}
}
