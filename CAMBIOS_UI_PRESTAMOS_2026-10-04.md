# Modernización Prestamin - préstamos e historial

- Login reconstruido con diseño moderno, sin credenciales precargadas, validación de campos y manejo de error de acceso.
- NuevoPrestamo: tema visual unificado, campos y paneles modernos, tablas ordenables, validación de cliente/monto/fecha, limpieza previa de cuotas y confirmación antes de registrar.
- HistorialDePrestamo2: paneles/campos/tablas modernizados, datos de resumen de solo lectura, tabla ordenable, estados de cuota en verde/rojo y estado general coloreado.
- Eliminación de préstamo protegida por modal de confirmación.
- DialogoModerno reutilizable para información, advertencias, errores y confirmaciones.
- EstadoCellRenderer reutilizable para PAGADO/ACTIVO/VIGENTE/HABILITADO (verde) y PENDIENTE/VENCIDO/INACTIVO/BLOQUEADO/MOROSO/ATRASADO (rojo).
- TemaPrestamin ampliado para reutilizar estilo en el resto de la aplicación.

Validación: ant compile -> BUILD SUCCESSFUL (56 clases).
