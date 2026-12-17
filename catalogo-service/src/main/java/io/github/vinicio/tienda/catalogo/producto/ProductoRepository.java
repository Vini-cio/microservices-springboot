package io.github.vinicio.tienda.catalogo.producto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

	List<Producto> findByNombreContainingIgnoreCaseOrderByIdAsc(String nombre);

	List<Producto> findAllByOrderByIdAsc();

	boolean existsByNombreIgnoreCase(String nombre);

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

	/**
	 * Descuenta stock de forma atómica: la condición {@code stock >= cantidad} va
	 * en el propio UPDATE, así dos pedidos simultáneos nunca dejan el stock en negativo.
	 *
	 * @return filas modificadas (0 si no había stock suficiente o el producto no existe)
	 */
	@Modifying(clearAutomatically = true)
	@Query("update Producto p set p.stock = p.stock - :cantidad where p.id = :id and p.stock >= :cantidad")
	int descontarStock(@Param("id") Long id, @Param("cantidad") int cantidad);

	@Modifying(clearAutomatically = true)
	@Query("update Producto p set p.stock = p.stock + :cantidad where p.id = :id")
	int devolverStock(@Param("id") Long id, @Param("cantidad") int cantidad);
}
