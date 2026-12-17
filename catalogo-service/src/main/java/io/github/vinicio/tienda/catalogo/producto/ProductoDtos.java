package io.github.vinicio.tienda.catalogo.producto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Objetos de entrada y salida de la API: la entidad nunca se expone directamente. */
public final class ProductoDtos {

	private ProductoDtos() {
	}

	public record ProductoRequest(
			@NotBlank @Size(max = 100) String nombre,
			@Size(max = 500) String descripcion,
			@NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal precio,
			@NotNull @PositiveOrZero Integer stock) {
	}

	public record ProductoResponse(Long id, String nombre, String descripcion, BigDecimal precio, int stock) {

		static ProductoResponse de(Producto p) {
			return new ProductoResponse(p.getId(), p.getNombre(), p.getDescripcion(), p.getPrecio(), p.getStock());
		}
	}

	public record MovimientoStockRequest(@NotNull @Positive @Max(1000) Integer cantidad) {
	}
}
