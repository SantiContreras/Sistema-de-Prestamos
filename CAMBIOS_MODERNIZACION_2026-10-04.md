# Prestamin - Modernización 2026-10-04

## Cambios implementados
- Nuevo tema visual reutilizable `TemaPrestamin` para tipografías, colores y tablas.
- Pantalla `ClientesAccion` reconstruida: inputs redondeados, tarjetas, tamaños uniformes, tabla moderna, buscador, validaciones, alta, modificación y baja lógica.
- `ClienteDao` corregido: cierre automático de Connection/PreparedStatement/ResultSet, errores visibles, DNI duplicado, JOINs y DISTINCT correctos, actualización de estado.
- Nuevo módulo `PagoCuotaModerno` para cobro de cuotas: búsqueda por DNI/nombre/apellido, tabla de cuotas pendientes, selección clara, importe y confirmación.
- Nuevo `PagoCuotaService`: pago transaccional. Actualiza cuota + saldo del cliente + historial de pagos en una sola transacción con rollback ante error.
- El menú principal de cobros abre el nuevo módulo moderno.
- Corrección del centrado de JInternalFrame en `Principal`.
- Tema global base Segoe UI y fondo uniforme.
- Classpath de NetBeans corregido para usar `lib/*.jar` locales en vez de rutas absolutas de otra PC.

## Validación
- Compilación completa realizada con `ant jar` sobre JDK 21.
- Resultado: BUILD SUCCESSFUL.
- Se generaron `dist/Prestamin.jar` y `ProgramaPrestamos/Prestamin4.jar`.

## Importante antes de producción
La compilación valida código y dependencias, pero el pago debe probarse contra una COPIA de `prestamin5` antes de instalarlo al cliente. Probar: pago exacto, pago parcial, pago superior, cuota vencida, último pago y rollback simulado.
