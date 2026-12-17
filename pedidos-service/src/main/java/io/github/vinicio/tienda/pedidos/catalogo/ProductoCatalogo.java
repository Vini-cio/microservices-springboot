package io.github.vinicio.tienda.pedidos.catalogo;

import java.math.BigDecimal;

/** Lo que el servicio de pedidos necesita saber de un producto del catálogo. */
public record ProductoCatalogo(Long id, String nombre, BigDecimal precio, int stock) {
}
