package io.github.vinicio.tienda.pedidos.pedido;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Pedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Instant fecha;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal total = BigDecimal.ZERO;

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "pedido_id", nullable = false)
	@OrderColumn(name = "posicion")
	private List<LineaPedido> lineas = new ArrayList<>();

	protected Pedido() {
		// requerido por JPA
	}

	public Pedido(Instant fecha) {
		this.fecha = fecha;
	}

	public void agregar(LineaPedido linea) {
		lineas.add(linea);
		total = total.add(linea.getSubtotal());
	}

	public Long getId() {
		return id;
	}

	public Instant getFecha() {
		return fecha;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public List<LineaPedido> getLineas() {
		return Collections.unmodifiableList(lineas);
	}
}
