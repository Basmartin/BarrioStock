# Informe de verificación de BarrioStock

## Actualización final

**21 casos superados** al contar por separado las 16 pruebas habituales, las cuatro de MySqlIT y el [ensayo de alta por JavaFX](revision/LEEME.md). La nueva prueba del anexo usó una instancia MySQL vacía en 13307. Se comprobó la compra de $1.200, la venta de $1.620, el proveedor y las 14 unidades mediante la interfaz y una nueva conexión JDBC.

Se ejecutó mvn clean verify con 16 pruebas correctas del modelo, JDBC/H2, mensajes y JavaFX. Se verificó que el formulario rechaza precios ambiguos y conserva el último inventario ante errores simulados de consulta. La prueba de contactos confirma que la base rechaza teléfonos con letras y dominios con puntos consecutivos.

Se ejecutaron los cuatro casos MySqlIT en una instancia independiente con TLS y la cuenta de aplicación, puerto 13308. Se cargaron los ejemplos y se repitieron las comprobaciones tras reiniciar el servidor. Se verificaron el CRUD, los recargos, el cambio de estado, los dos mensajes de duplicidad, la FK de proveedor ausente y las restricciones de teléfono y correo. El conjunto final contiene ocho productos y 168 unidades. La prueba de integración utiliza la propiedad puertoPruebas para comprobar el puerto alternativo. Por defecto comprueba 3307.

La migración de la instancia habitual se validó antes de aplicarla. Conservó tres proveedores y ocho productos con 168 unidades. A continuación se mantiene como referencia la verificación de la versión anterior.

## Resultado anterior

Se abrió la aplicación con iniciar-barriostock.bat tras apagar el servidor con detener-mysql.bat. La instancia recuperó tres proveedores, ocho productos y 168 unidades. El proceso de JavaFX cargó Connector/J sin incluir H2 en su línea de ejecución. El servidor escuchó en 127.0.0.1:3307 y la cuenta de la aplicación fue barriostock@127.0.0.1, con cifrado TLS_AES_128_GCM_SHA256.

Se verificó la suma publicada del ZIP de MySQL 8.4.13.1 y la firma de Oracle. El servidor devuelve 8.4.13 en VERSION(). Se ejecutaron database/crear.sql y database/schema.sql en la instancia nueva.

## Pruebas separadas por motor

| Ejecución | Resultado |
| --- | --- |
| mvn verify | 9 pruebas de dominio, configuración, H2 y JavaFX superadas |
| MySqlIT.ejemplos | Alta JDBC de 3 proveedores, 4 perecibles y 4 no perecibles |
| MySqlIT.flujo | Alta de muestras, recargos, código duplicado, búsqueda, edición, cambio de estado, reapertura, cancelación y confirmación de eliminación |
| MySqlIT.restricciones | Rechazo de entradas inválidas, proveedor duplicado, relación inexistente y modificación del código |
| MySqlIT.reapertura | En otra ejecución tras reiniciar el servidor se verificaron la carga, los indicadores, el filtro por proveedor y la ficha de edición |

Las cuatro pruebas de MySQL finalizaron correctamente. La carga de ejemplos se ejecutó por separado y las otras tres también se repitieron juntas. No se cuentan repeticiones como pruebas distintas. Los registros iniciales se crearon desde el repositorio y las interacciones se automatizaron sobre escenas JavaFX reales. El alta completa desde el formulario se probó en la suite H2.

## Controles de negocio e integridad

- Con costo de $1.000, el precio mostrado fue $1.250 para perecibles y $1.350 para no perecibles. Los factores 1,25 y 1,35 se multiplican por el costo usando BigDecimal y redondeo HALF_UP a dos decimales.
- La búsqueda por «muestra» devolvió dos resultados y el código PR-9902 redujo la tabla a uno. Al buscar «Valle Verde» aparecieron tres productos.
- Tras añadir dos muestras, los indicadores marcaron 10 productos y 177 unidades. Al editar el stock de 5 a 11, las unidades pasaron a 183. El producto conservó el estado ACTIVO y las 11 unidades al reabrir. Cancelar mantuvo las diez filas. Confirmar dejó nueve productos y 172 unidades. Tras retirar la otra muestra quedaron 8 productos y 168 unidades.
- El alta duplicada revirtió también el alta del proveedor asociado. La cuenta de la aplicación carece de permiso para modificar el código. Se verificaron con SHOW CREATE TABLE e information_schema dos claves primarias, una clave foránea y diez CHECK activos, cuatro de proveedor y seis de producto.
- Los controladores acceden a los datos mediante ProductoRepository. No importan JDBC ni el DAO. La implementación JdbcProductoDao usa PreparedStatement, valores parametrizados, try-with-resources y una transacción para guardar proveedor y producto. Los SELECT de listado son fijos sin datos externos. El cálculo se despacha por polimorfismo a partir de Producto y Vendible. No se incorporaron variantes.

## Capturas de JavaFX con MySQL

### Inventario al reabrir

![Inventario con ocho productos y 168 unidades](mysql-inventario.png)

### Búsqueda por proveedor

![Tres productos del proveedor Valle Verde](mysql-busqueda.png)

### Edición de un perecible

![Ficha de leche entera con el código bloqueado](mysql-edicion.png)

## Observaciones

Surefire advierte que JavaFX se carga desde un módulo sin nombre durante las pruebas. Las ventanas se mostraron y las pruebas pasaron. Las credenciales DPAPI corresponden al usuario de este computador. El certificado local es autofirmado. Los ejemplos son ficticios y las comprobaciones de reapertura se basan en el conjunto inicial.
