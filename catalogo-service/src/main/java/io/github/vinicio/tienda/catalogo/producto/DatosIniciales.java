package io.github.vinicio.tienda.catalogo.producto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;

/** Carga unos productos de ejemplo la primera vez, para poder probar la API nada más arrancar. */
@Configuration
class DatosIniciales {

	private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

	@Bean
	ApplicationRunner cargarProductos(ProductoRepository repositorio) {
		return args -> {
			if (repositorio.count() > 0) {
				return;
			}
			try {
				repositorio.saveAll(List.of(
					new Producto("Teclado mecánico", "Switches marrones, distribución en español", new BigDecimal("79.90"), 25),
					new Producto("Ratón inalámbrico", "Sensor de 16 000 DPI y batería de 70 horas", new BigDecimal("39.50"), 40),
					new Producto("Monitor 27\"", "Panel IPS 2560×1440 a 144 Hz", new BigDecimal("289.00"), 8),
					new Producto("Auriculares", "Cancelación de ruido y micrófono desmontable", new BigDecimal("119.99"), 15),
					new Producto("Webcam Full HD", "1080p a 60 fps con enfoque automático", new BigDecimal("54.00"), 3)));
			} catch (DataIntegrityViolationException e) {
				// con varias instancias y una base compartida, otra instancia pudo cargarlos a la vez
				log.info("Los productos de ejemplo ya los cargó otra instancia");
			}
		};
	}
}
