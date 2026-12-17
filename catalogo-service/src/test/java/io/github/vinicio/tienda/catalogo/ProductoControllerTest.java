package io.github.vinicio.tienda.catalogo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class ProductoControllerTest {

	@Autowired
	MockMvc mvc;

	@Test
	void listaLosProductosDeEjemplo() throws Exception {
		mvc.perform(get("/productos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(5)))
				.andExpect(jsonPath("$[0].nombre").value("Teclado mecánico"))
				.andExpect(header().exists("X-Atendido-Por"));
	}

	@Test
	void filtraPorNombreSinDistinguirMayusculas() throws Exception {
		mvc.perform(get("/productos").param("nombre", "RATÓN"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].precio").value(39.50));
	}

	@Test
	void creaUnProductoYDevuelveSuUbicacion() throws Exception {
		mvc.perform(post("/productos").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "  Alfombrilla XL ", "descripcion": "90×40 cm", "precio": 19.99, "stock": 50}
				"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/productos/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nombre").value("Alfombrilla XL"));
	}

	@Test
	void rechazaDatosNoValidosConDetallePorCampo() throws Exception {
		mvc.perform(post("/productos").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "", "precio": 0, "stock": -1}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(header().string("Content-Type", "application/problem+json"))
				.andExpect(jsonPath("$.title").value("Datos no válidos"))
				.andExpect(jsonPath("$.errores.nombre").exists())
				.andExpect(jsonPath("$.errores.precio").exists())
				.andExpect(jsonPath("$.errores.stock").exists());
	}

	@Test
	void noPermiteDosProductosConElMismoNombre() throws Exception {
		mvc.perform(post("/productos").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "teclado MECÁNICO", "precio": 10, "stock": 1}
				"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Producto duplicado"));

		mvc.perform(put("/productos/2").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "Teclado mecánico", "precio": 10, "stock": 1}
				"""))
				.andExpect(status().isConflict());
	}

	@Test
	void actualizaYEliminaUnProducto() throws Exception {
		mvc.perform(put("/productos/1").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "Teclado mecánico TKL", "precio": 69.90, "stock": 10}
				"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Teclado mecánico TKL"))
				.andExpect(jsonPath("$.stock").value(10));

		mvc.perform(delete("/productos/1")).andExpect(status().isNoContent());
		mvc.perform(get("/productos/1")).andExpect(status().isNotFound());
	}

	@Test
	void devuelve404ConProblemDetailSiNoExiste() throws Exception {
		mvc.perform(get("/productos/999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Producto no encontrado"))
				.andExpect(jsonPath("$.productoId").value(999));
	}

	@Test
	void reservaYLiberaStock() throws Exception {
		mvc.perform(post("/productos/5/reservas").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 2}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stock").value(1));

		mvc.perform(post("/productos/5/liberaciones").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 2}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.stock").value(3));
	}

	@Test
	void noPermiteReservarMasDeLoQueHay() throws Exception {
		mvc.perform(post("/productos/5/reservas").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\": 4}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Stock insuficiente"))
				.andExpect(jsonPath("$.disponible").value(3))
				.andExpect(jsonPath("$.solicitado").value(4));

		mvc.perform(get("/productos/5")).andExpect(jsonPath("$.stock").value(3));
	}
}
