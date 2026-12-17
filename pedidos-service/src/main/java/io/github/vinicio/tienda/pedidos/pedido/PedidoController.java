package io.github.vinicio.tienda.pedidos.pedido;

import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.CrearPedidoRequest;
import io.github.vinicio.tienda.pedidos.pedido.PedidoDtos.PedidoResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

	private final PedidoService servicio;

	public PedidoController(PedidoService servicio) {
		this.servicio = servicio;
	}

	@PostMapping
	public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody CrearPedidoRequest datos) {
		PedidoResponse pedido = servicio.crear(datos);
		var ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(pedido.id()).toUri();
		return ResponseEntity.created(ubicacion).body(pedido);
	}

	@GetMapping
	public List<PedidoResponse> listar() {
		return servicio.listar();
	}

	@GetMapping("/{id}")
	public PedidoResponse obtener(@PathVariable Long id) {
		return servicio.obtener(id);
	}
}
