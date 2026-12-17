package io.github.vinicio.tienda.pedidos;

import io.github.vinicio.tienda.pedidos.catalogo.CatalogoClient;
import io.github.vinicio.tienda.pedidos.catalogo.CatalogoNoDisponibleException;
import io.github.vinicio.tienda.pedidos.catalogo.ErrorDeNegocio;
import io.github.vinicio.tienda.pedidos.catalogo.ProductoCatalogo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class PedidoControllerTest {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CatalogoClient catalogo;

	@Test
	void creaUnPedidoYLoPuedeConsultar() throws Exception {
		when(catalogo.reservar(3L, 1)).thenReturn(new ProductoCatalogo(3L, "Monitor 27\"", new BigDecimal("289.00"), 7));

		String ubicacion = mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("""
				{"lineas": [{"productoId": 3, "cantidad": 1}]}
				"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/pedidos/\\d+")))
				.andExpect(jsonPath("$.total").value(289.00))
				.andExpect(jsonPath("$.lineas[0].nombre").value("Monitor 27\""))
				.andReturn().getResponse().getHeader("Location");

		mvc.perform(get(ubicacion))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.lineas[0].precioUnitario").value(289.00));
	}

	@Test
	void validaLasLineasDelPedido() throws Exception {
		mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("""
				{"lineas": [{"productoId": -1, "cantidad": 0}]}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores['lineas[0].productoId']").exists())
				.andExpect(jsonPath("$.errores['lineas[0].cantidad']").exists());

		mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("{\"lineas\": []}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.lineas").exists());
	}

	@Test
	void traduceLosErroresDelCatalogo() throws Exception {
		when(catalogo.reservar(99L, 1)).thenThrow(ErrorDeNegocio.productoInexistente(99L));
		when(catalogo.reservar(1L, 1)).thenThrow(new CatalogoNoDisponibleException(new RuntimeException()));

		mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("""
				{"lineas": [{"productoId": 99, "cantidad": 1}]}
				"""))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.title").value("Producto inexistente"));

		mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("""
				{"lineas": [{"productoId": 1, "cantidad": 1}]}
				"""))
				.andExpect(status().isServiceUnavailable())
				.andExpect(header().string("Retry-After", "10"))
				.andExpect(jsonPath("$.title").value("Catálogo no disponible"));
	}

	@Test
	void devuelve404SiElPedidoNoExiste() throws Exception {
		mvc.perform(get("/pedidos/12345"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Pedido no encontrado"));
	}
}
