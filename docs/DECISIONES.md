# Decisiones técnicas

## 1. La base de datos impide las reservas duplicadas

**Problema.** Si el código comprueba que la mesa está libre y después guarda, dos peticiones simultáneas pueden ver la mesa libre y guardar las dos.

**Decisión.** Una restricción `EXCLUDE` de PostgreSQL rechaza dos reservas activas de la misma mesa con horarios solapados. El backend convierte ese error en un `409 Conflict`.

**Alternativas.** Bloquear la fila de la mesa (`SELECT … FOR UPDATE`) también funciona, pero depende de que todo el código se acuerde de hacerlo. Un `synchronized` en Java deja de servir con más de una instancia.

**Coste.** Nos ata a PostgreSQL, y los tests necesitan una base de datos real.

**Complemento: turno por mesa.** Al probar con 8 reservas simultáneas no hubo duplicados, pero sí interbloqueos: cada `INSERT` esperaba a los demás para saber si se solapaban, y PostgreSQL los cancelaba de uno en uno, a uno por segundo. Por eso `ReservaService` bloquea antes la fila de la mesa, y las reservas de esa mesa entran por turno. Es una mejora de rapidez y claridad del error: si algún código olvidara el bloqueo, la restricción seguiría impidiendo el duplicado.

## 2. Sesión con cookie en lugar de JWT

**Decisión.** Sesión de servidor, con cookie `HttpOnly` y protección CSRF.

**Motivo.** Solo hay un cliente web, servido desde el mismo dominio. La sesión se puede cerrar al instante y JavaScript no puede leer la cookie. JWT tendría sentido con una app móvil o varios servicios.

**Coste.** Las sesiones están en memoria: se pierden al reiniciar, y con varias instancias habría que compartirlas.

## 3. Una sola aplicación

**Decisión.** Un único backend, organizado por funcionalidad (`usuario`, `mesa`, `reserva`), que en producción también sirve el frontend.

**Motivo.** Un solo despliegue y sin CORS. Los microservicios añadirían complejidad sin resolver ningún problema de este proyecto.

## 4. Tests contra PostgreSQL real

**Decisión.** Testcontainers en lugar de H2.

**Motivo.** H2 no admite la restricción de la decisión 1, así que los tests no probarían lo más importante.

## 5. Fechas en UTC

**Decisión.** Se guardan como `timestamptz`, se tratan como `Instant` y se muestran en la hora del restaurante (`Europe/Madrid`).

**Motivo.** Evita errores en los cambios de hora de marzo y octubre.
