#!/usr/bin/env bash
# Prueba de extremo a extremo contra la tienda ya levantada (en local o con Docker).
# Uso: scripts/prueba-humo.sh [url-del-gateway]
set -euo pipefail

API="${1:-http://localhost:8080}"
ESPERA_MAX=180
RESPUESTA=$(mktemp)
trap 'rm -f "$RESPUESTA"' EXIT

falla() { echo "FALLO: $*" >&2; exit 1; }

estado() { # método ruta [cuerpo] -> imprime el código HTTP y deja el cuerpo en el archivo $RESPUESTA
	local cuerpo="${3:-}"
	if [ -n "$cuerpo" ]; then
		curl -s -o "$RESPUESTA" -w '%{http_code}' -X "$1" "$API$2" -H 'Content-Type: application/json' -d "$cuerpo"
	else
		curl -s -o "$RESPUESTA" -w '%{http_code}' -X "$1" "$API$2"
	fi
}

esperar() { # ruta: espera a que el gateway la enrute (los servicios tardan en registrarse en Eureka)
	local inicio=$SECONDS
	until [ "$(estado GET "$1")" = 200 ]; do
		[ $((SECONDS - inicio)) -lt $ESPERA_MAX ] || falla "$1 no respondió en ${ESPERA_MAX}s"
		sleep 3
	done
	echo "ok  $1 disponible tras $((SECONDS - inicio))s"
}

esperar /productos
esperar /pedidos

# El servicio de pedidos puede tardar unos segundos más en ver al catálogo en Eureka. Mientras
# tanto responde 503, que garantiza que no se reservó nada, así que se puede reintentar sin riesgo.
inicio=$SECONDS
while [ "$(estado POST /pedidos '{"lineas":[{"productoId":1,"cantidad":2},{"productoId":2,"cantidad":1}]}')" = 503 ]; do
	[ $((SECONDS - inicio)) -lt $ESPERA_MAX ] || falla "pedidos no llegó a ver el catálogo: $(cat "$RESPUESTA")"
	sleep 3
done
grep -q '"id"' "$RESPUESTA" || falla "crear pedido: $(cat "$RESPUESTA")"
grep -q '"total":199.30' "$RESPUESTA" || falla "total inesperado: $(cat "$RESPUESTA")"
echo "ok  pedido creado con total 199.30"

[ "$(estado POST /pedidos '{"lineas":[{"productoId":1,"cantidad":1},{"productoId":5,"cantidad":50}]}')" = 409 ] \
	|| falla "se esperaba 409 por falta de stock: $(cat "$RESPUESTA")"
echo "ok  pedido sin stock rechazado con 409"

estado GET /productos/1 >/dev/null
grep -q '"stock":23' "$RESPUESTA" || falla "el stock reservado no se devolvió: $(cat "$RESPUESTA")"
echo "ok  el stock del pedido fallido se devolvió al catálogo"

[ "$(estado POST /pedidos '{"lineas":[{"productoId":999,"cantidad":1}]}')" = 422 ] \
	|| falla "se esperaba 422 por producto inexistente: $(cat "$RESPUESTA")"
echo "ok  producto inexistente rechazado con 422"

echo "Todo correcto."
