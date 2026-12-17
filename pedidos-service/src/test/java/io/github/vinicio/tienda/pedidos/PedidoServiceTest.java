package io.github.vinicio.tienda.pedidos;

import io.github.vinicio.tienda.pedidos.catalogo.CatalogoClient;
import io.github.vinicio.tienda.pedidos.catalogo.CatalogoNoDisponibleException;
import io.github.vinicio.tienda.pedidos.catalogo.ErrorDeNegocio;
import io.github.vinicio.tienda.pedidos.catalogo.ProductoCatalogo;
import io.github.vinicio.tienda.pedidos.pedido.Pedido;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.CrearPedidoRequest;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.LineaRequest;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.PedidoResponse;
import io.github.vinicio.tienda.pedidos.pedido.PedidoRepository;
import io.github.vinicio.tienda.pedidos.pedido.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PedidoServiceTest {

	private static final Instant AHORA = Instant.parse("2026-12-17T10:00:00Z");

	private final PedidoRepository repositorio = mock(PedidoRepository.class);
	private final CatalogoClient catalogo = mock(CatalogoClient.class);
	private final PedidoService servicio = new PedidoService(repositorio, catalogo, Clock.fixed(AHORA, ZoneOffset.UTC));

	@BeforeEach
	void guardarDevuelveElMismoPedido() {
		when(repositorio.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void calculaSubtotalesYTotalConLosPreciosDelCatalogo() {
		when(catalogo.reservar(1L, 2)).thenReturn(new ProductoCatalogo(1L, "Teclado", new BigDecimal("79.90"), 23));
		when(catalogo.reservar(2L, 1)).thenReturn(new ProductoCatalogo(2L, "Ratón", new BigDecimal("39.50"), 39));

		PedidoResponse pedido = servicio.crear(pedido(linea(1L, 2), linea(2L, 1)));

		assertThat(pedido.fecha()).isEqualTo(AHORA);
		assertThat(pedido.total()).isEqualByComparingTo("199.30");
		assertThat(pedido.lineas()).extracting(l -> l.subtotal().toPlainString()).containsExactly("159.80", "39.50");
	}

	@Test
	void agrupaLineasDelMismoProductoEnUnaSolaReserva() {
		when(catalogo.reservar(1L, 5)).thenReturn(new ProductoCatalogo(1L, "Teclado", new BigDecimal("10.00"), 0));

		PedidoResponse pedido = servicio.crear(pedido(linea(1L, 2), linea(1L, 3)));

		assertThat(pedido.lineas()).singleElement().satisfies(l -> assertThat(l.cantidad()).isEqualTo(5));
		verify(catalogo).reservar(1L, 5);
	}

	@Test
	void siFallaUnaReservaDevuelveLasAnterioresYNoGuarda() {
		when(catalogo.reservar(1L, 2)).thenReturn(new ProductoCatalogo(1L, "Teclado", new BigDecimal("79.90"), 23));
		when(catalogo.reservar(5L, 9)).thenThrow(ErrorDeNegocio.stockInsuficiente(5L, "Quedan 3"));

		assertThatThrownBy(() -> servicio.crear(pedido(linea(1L, 2), linea(5L, 9))))
				.isInstanceOf(ErrorDeNegocio.class)
				.hasMessageContaining("Quedan 3");

		verify(catalogo).liberar(1L, 2);
		verify(repositorio, never()).save(any());
	}

	@Test
	void siElCatalogoCaeDevuelveLoReservadoYPropagaEl503() {
		when(catalogo.reservar(1L, 1)).thenReturn(new ProductoCatalogo(1L, "Teclado", new BigDecimal("79.90"), 24));
		when(catalogo.reservar(2L, 1)).thenThrow(new CatalogoNoDisponibleException(new RuntimeException("timeout")));

		assertThatThrownBy(() -> servicio.crear(pedido(linea(1L, 1), linea(2L, 1))))
				.isInstanceOf(CatalogoNoDisponibleException.class);

		verify(catalogo).liberar(1L, 1);
	}

	private static CrearPedidoRequest pedido(LineaRequest... lineas) {
		return new CrearPedidoRequest(List.of(lineas));
	}

	private static LineaRequest linea(Long productoId, int cantidad) {
		return new LineaRequest(productoId, cantidad);
	}
}
