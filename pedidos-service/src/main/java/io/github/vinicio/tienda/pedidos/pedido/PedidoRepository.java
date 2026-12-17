package io.github.vinicio.tienda.pedidos.pedido;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

	@EntityGraph(attributePaths = "lineas")
	List<Pedido> findAllByOrderByIdDesc();

	@EntityGraph(attributePaths = "lineas")
	Optional<Pedido> findWithLineasById(Long id);
}
