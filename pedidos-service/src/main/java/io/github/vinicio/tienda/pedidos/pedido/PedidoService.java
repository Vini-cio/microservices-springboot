package io.github.vinicio.tienda.pedidos.pedido;

import io.github.vinicio.tienda.pedidos.catalogo.CatalogoClient;
import io.github.vinicio.tienda.pedidos.catalogo.ProductoCatalogo;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.CrearPedidoRequest;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.LineaRequest;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.PedidoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PedidoService {

	private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

	private final PedidoRepository repositorio;
	private final CatalogoClient catalogo;
	private final Clock reloj;

	public PedidoService(PedidoRepository repositorio, CatalogoClient catalogo, Clock reloj) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
		this.reloj = reloj;
	}

	/**
	 * Reserva el stock de cada línea en el catálogo y guarda el pedido. Las reservas son
	 * llamadas a otro servicio, así que no pueden deshacerse con un rollback: si algo falla
	 * a mitad de camino, se devuelve al catálogo todo lo reservado hasta ese momento.
	 */
	public PedidoResponse crear(CrearPedidoRequest datos) {
		Map<Long, Integer> cantidades = agrupar(datos.lineas());
		List<LineaPedido> reservadas = new ArrayList<>();
		try {
			for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
				ProductoCatalogo producto = catalogo.reservar(entrada.getKey(), entrada.getValue());
				reservadas.add(new LineaPedido(producto.id(), producto.nombre(), producto.precio(), entrada.getValue()));
			}
			Pedido pedido = new Pedido(Instant.now(reloj));
			reservadas.forEach(pedido::agregar);
			return PedidoResponse.de(repositorio.save(pedido));
		} catch (RuntimeException e) {
			compensar(reservadas);
			throw e;
		}
	}

	@Transactional(readOnly = true)
	public List<PedidoResponse> listar() {
		return repositorio.findAllByOrderByIdDesc().stream().map(PedidoResponse::de).toList();
	}

	@Transactional(readOnly = true)
	public PedidoResponse obtener(Long id) {
		return repositorio.findWithLineasById(id).map(PedidoResponse::de)
				.orElseThrow(() -> new PedidoNoEncontradoException(id));
	}

	/** Si el mismo producto aparece en varias líneas, se suma en una sola reserva. */
	private static Map<Long, Integer> agrupar(List<LineaRequest> lineas) {
		Map<Long, Integer> cantidades = new LinkedHashMap<>();
		for (LineaRequest linea : lineas) {
			cantidades.merge(linea.productoId(), linea.cantidad(), Integer::sum);
		}
		return cantidades;
	}

	private void compensar(List<LineaPedido> reservadas) {
		for (LineaPedido linea : reservadas) {
			try {
				catalogo.liberar(linea.getProductoId(), linea.getCantidad());
			} catch (RuntimeException e) {
				// en un sistema real esto iría a una cola de reintentos
				log.error("No se pudo devolver {} uds. del producto {} al catálogo", linea.getCantidad(),
						linea.getProductoId(), e);
			}
		}
	}
}
