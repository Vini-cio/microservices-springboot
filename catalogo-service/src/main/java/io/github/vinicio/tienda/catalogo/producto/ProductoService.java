package io.github.vinicio.tienda.catalogo.producto;

import io.github.vinicio.tienda.catalogo.producto.ProductoDtos.ProductoRequest;
import io.github.vinicio.tienda.catalogo.producto.ProductoDtos.ProductoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductoService {

	private final ProductoRepository repositorio;

	public ProductoService(ProductoRepository repositorio) {
		this.repositorio = repositorio;
	}

	public List<ProductoResponse> listar(String nombre) {
		List<Producto> productos = StringUtils.hasText(nombre)
				? repositorio.findByNombreContainingIgnoreCaseOrderByIdAsc(nombre.trim())
				: repositorio.findAllByOrderByIdAsc();
		return productos.stream().map(ProductoResponse::de).toList();
	}

	public ProductoResponse obtener(Long id) {
		return ProductoResponse.de(buscar(id));
	}

	@Transactional
	public ProductoResponse crear(ProductoRequest datos) {
		String nombre = datos.nombre().trim();
		if (repositorio.existsByNombreIgnoreCase(nombre)) {
			throw new ProductoDuplicadoException(nombre);
		}
		Producto producto = new Producto(nombre, datos.descripcion(), datos.precio(), datos.stock());
		return ProductoResponse.de(repositorio.save(producto));
	}

	@Transactional
	public ProductoResponse actualizar(Long id, ProductoRequest datos) {
		Producto producto = buscar(id);
		String nombre = datos.nombre().trim();
		if (repositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
			throw new ProductoDuplicadoException(nombre);
		}
		producto.actualizar(nombre, datos.descripcion(), datos.precio(), datos.stock());
		return ProductoResponse.de(producto);
	}

	@Transactional
	public void eliminar(Long id) {
		repositorio.delete(buscar(id));
	}

	/** Aparta stock para un pedido; falla con 409 si no alcanza. */
	@Transactional
	public ProductoResponse reservar(Long id, int cantidad) {
		Producto producto = buscar(id);
		if (repositorio.descontarStock(id, cantidad) == 0) {
			throw new StockInsuficienteException(producto, cantidad);
		}
		return ProductoResponse.de(buscar(id));
	}

	/** Devuelve stock reservado, por ejemplo cuando un pedido no llega a completarse. */
	@Transactional
	public ProductoResponse liberar(Long id, int cantidad) {
		if (repositorio.devolverStock(id, cantidad) == 0) {
			throw new ProductoNoEncontradoException(id);
		}
		return ProductoResponse.de(buscar(id));
	}

	private Producto buscar(Long id) {
		return repositorio.findById(id).orElseThrow(() -> new ProductoNoEncontradoException(id));
	}
}
