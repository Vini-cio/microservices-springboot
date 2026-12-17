package io.github.vinicio.tienda.catalogo.producto;

import io.github.vinicio.tienda.catalogo.producto.ProductoDtos.MovimientoStockRequest;
import io.github.vinicio.tienda.catalogo.producto.ProductoDtos.ProductoRequest;
import io.github.vinicio.tienda.catalogo.producto.ProductoDtos.ProductoResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/productos")
public class ProductoController {

	private final ProductoService servicio;

	public ProductoController(ProductoService servicio) {
		this.servicio = servicio;
	}

	@GetMapping
	public List<ProductoResponse> listar(@RequestParam(required = false) String nombre) {
		return servicio.listar(nombre);
	}

	@GetMapping("/{id}")
	public ProductoResponse obtener(@PathVariable Long id) {
		return servicio.obtener(id);
	}

	@PostMapping
	public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest datos) {
		ProductoResponse creado = servicio.crear(datos);
		var ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creado.id()).toUri();
		return ResponseEntity.created(ubicacion).body(creado);
	}

	@PutMapping("/{id}")
	public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
		return servicio.actualizar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id) {
		servicio.eliminar(id);
	}

	@PostMapping("/{id}/reservas")
	public ProductoResponse reservar(@PathVariable Long id, @Valid @RequestBody MovimientoStockRequest datos) {
		return servicio.reservar(id, datos.cantidad());
	}

	@PostMapping("/{id}/liberaciones")
	public ProductoResponse liberar(@PathVariable Long id, @Valid @RequestBody MovimientoStockRequest datos) {
		return servicio.liberar(id, datos.cantidad());
	}
}
