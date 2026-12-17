package io.github.vinicio.tienda.pedidos.pedido;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.math.BigDecimal;

/**
 * Una línea guarda el nombre y el precio que tenía el producto al hacer el pedido:
 * si luego cambian en el catálogo, el pedido no se altera.
 */
@Entity
public class LineaPedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long productoId;

	@Column(nullable = false, length = 100)
	private String nombre;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal precioUnitario;

	@Column(nullable = false)
	private int cantidad;

	protected LineaPedido() {
		// requerido por JPA
	}

	public LineaPedido(Long productoId, String nombre, BigDecimal precioUnitario, int cantidad) {
		this.productoId = productoId;
		this.nombre = nombre;
		this.precioUnitario = precioUnitario;
		this.cantidad = cantidad;
	}

	public BigDecimal getSubtotal() {
		return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
	}

	public Long getProductoId() {
		return productoId;
	}

	public String getNombre() {
		return nombre;
	}

	public BigDecimal getPrecioUnitario() {
		return precioUnitario;
	}

	public int getCantidad() {
		return cantidad;
	}
}
