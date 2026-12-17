package io.github.vinicio.tienda.pedidos.pedido;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class PedidoDtos {

	private PedidoDtos() {
	}

	public record CrearPedidoRequest(@NotEmpty @Size(max = 20) List<@Valid @NotNull LineaRequest> lineas) {
	}

	public record LineaRequest(@NotNull @Positive Long productoId, @NotNull @Positive @Max(100) Integer cantidad) {
	}

	public record PedidoResponse(Long id, Instant fecha, BigDecimal total, List<LineaResponse> lineas) {

		static PedidoResponse de(Pedido p) {
			return new PedidoResponse(p.getId(), p.getFecha(), p.getTotal(),
					p.getLineas().stream().map(LineaResponse::de).toList());
		}
	}

	public record LineaResponse(Long productoId, String nombre, BigDecimal precioUnitario, int cantidad,
			BigDecimal subtotal) {

		static LineaResponse de(LineaPedido l) {
			return new LineaResponse(l.getProductoId(), l.getNombre(), l.getPrecioUnitario(), l.getCantidad(),
					l.getSubtotal());
		}
	}
}
