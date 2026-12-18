# BarrioStock

Aplicación JavaFX de inventario para PYMES de barrio. Simulacro de Programación Orientada a Objetos de Duoc UC. La aplicación utiliza MySQL por JDBC. H2 tiene alcance de prueba en Maven.

## Inicio en PowerShell

Desde la raíz de BarrioStock, con JDK 21 y JAVA_HOME apuntando al JDK, ejecuta lo siguiente para verificar el proyecto.

```powershell
.\entorno.ps1
mvn -v
mvn clean verify
```

El script habilita Maven 3.9.11 durante la sesión. Descarga la distribución oficial si falta y comprueba SHA-256. La caché se guarda en .tools/repository mediante .mvn/maven.config. La primera descarga requiere acceso a Maven Central. Las pruebas JavaFX abren ventanas brevemente y necesitan un escritorio gráfico.

## Preparar MySQL

Para una instalación nueva usa MySQL 8 con soporte de restricciones CHECK. Desde la raíz, abre el cliente de línea de comandos de MySQL con una cuenta autorizada a crear la base. La opción -p solicita la clave de forma interactiva.

```powershell
mysql -u USUARIO_ADMINISTRADOR -p
```

En el cliente ejecuta `SOURCE database/crear.sql`. Este archivo crea barriostock_db, la selecciona y carga [schema.sql](database/schema.sql). Para Workbench, ejecuta las primeras dos sentencias de crear.sql y luego schema.sql en el esquema seleccionado. El script está pensado para una base nueva. No elimina tablas ni migra la versión provisional. Si ya existen tablas, revisa su estructura antes de importar.

Para el uso diario basta con SELECT e INSERT en proveedor y SELECT, INSERT, UPDATE y DELETE en producto. La aplicación nunca requiere que la contraseña se escriba en el código. En la terminal donde habilitaste Maven usa una cuenta MySQL de práctica.

```powershell
$env:BARRIO_DB_URL = 'jdbc:mysql://localhost:3306/barriostock_db?connectTimeout=4000&socketTimeout=8000'
$credencial = Get-Credential -Message 'Cuenta MySQL de BarrioStock'
$env:BARRIO_DB_USER = $credencial.UserName
$env:BARRIO_DB_PASSWORD = $credencial.GetNetworkCredential().Password
try { mvn javafx:run } finally { Remove-Item Env:BARRIO_DB_PASSWORD }
```

La URL mostrada es la predeterminada. Las variables se leen al iniciar. Si faltan credenciales o conexión, la ventana informa el problema. Nunca se cambia automáticamente a H2. Usa solo datos ficticios.

## Operaciones

- **Nuevo producto** permite seleccionar un proveedor o registrar uno con identificador, nombre, teléfono y correo. Si no hay proveedores, se abre el alta directamente. La transacción revierte ambas inserciones si falla una.
- El código debe tener el formato PR-0001. Es único e inmutable en la aplicación. El producto comienza en REGISTRADO. El precio de compra es positivo y el stock es un entero no negativo.
- **Perecible** requiere fecha válida y temperatura en °C. El precio de venta es el de compra multiplicado por 1,25. **No perecible** requiere envase y meses enteros positivos. Su factor es 1,35.
- **Buscar** filtra al escribir por código, nombre o proveedor. Los indicadores cuentan todos los productos y suman sus unidades, incluso al filtrar. **Actualizar** vuelve a consultar la base.
- **Editar** precarga los datos, permite cambiar el tipo y conserva el código y el estado. **Cambiar estado** permite elegir REGISTRADO, ACTIVO o RETIRADO. **Eliminar** exige confirmación y conserva al proveedor. No se aplican restricciones de transición, descuentos, cupos ni otras variantes.

### Criterios de implementación

Los importes usan BigDecimal con dos decimales y redondeo HALF_UP al calcular la venta. Se acepta coma o punto decimal sin separador de miles. Precio de compra y temperatura admiten hasta 17 dígitos enteros y dos decimales. Se usa el límite físico de −273,15 °C. La fecha puede estar vencida para representar inventario existente. El envase es texto libre. Los campos de texto generales admiten hasta 255 caracteres. El identificador del proveedor se introduce manualmente. Estos criterios técnicos pueden ajustarse si se precisan otras reglas.

## Arquitectura y defensa

1. Main carga la vista FXML y conecta InventarioController con ProductoRepository. Ambas ventanas comparten inventario.css.
2. FormularioController valida la entrada y construye ProductoPerecible o ProductoNoPerecible. Ambos heredan Producto, que implementa Vendible. La columna de venta invoca calcularPrecioVenta de forma polimórfica.
3. Los controladores delegan la persistencia al repositorio. Las operaciones JDBC se ejecutan en hilos virtuales y los resultados se aplican en el hilo JavaFX.
4. ProductoRepository recibe la interfaz ProductoDao. JdbcProductoDao prepara las sentencias, obtiene conexiones de Conexion, controla transacciones, comprueba filas y cierra los recursos con try-with-resources.
5. La tabla observa una colección filtrada y ordenada. Tras guardar, la vista vuelve a consultar MySQL. Consulta el [modelo entidad–relación en 3FN](database/MER.md) para ver la relación uno a muchos y las restricciones de subtipos.

## Bitácora de práctica

- **Punto de partida**. Se conservó la primera versión en Git. Se había corregido la declaración XML del POM, verificado Java 21 y aislado Maven y sus dependencias. No se cambió el PATH global.
- **Modelo**. Se implementaron clases, interfaz, estados, validaciones y cálculos. El catálogo operativo usa Producto en lugar de la proyección inicial ResumenProducto.
- **Persistencia**. Se sustituyó el esquema provisional por proveedor y producto, con clave foránea, controles de consistencia y alta transaccional. El antiguo esquema queda disponible en el commit inicial.
- **Interfaz**. Se añadieron indicadores, tabla de siete columnas, formulario dinámico, edición, búsqueda, proveedor y cambio de estado. Se comprobó el inicio con javafx:run y se revisaron capturas de ambas vistas.
- **Verificación**. Maven clean verify completó 9 pruebas sin fallos ni omisiones. ModeloTest contiene 2 pruebas de dominio. InventarioTest incluye 6 pruebas de configuración y JDBC, con H2 en modo MySQL, una de ellas con archivo temporal para cerrar todas las conexiones y reabrir. VistaTest ejecuta un flujo JavaFX con H2 que incluye alta, filtro, estado, eliminación cancelada y confirmada, y edición. Surefire mostró una advertencia de módulo JavaFX sin nombre. Para generar capturas de prueba en target usa `mvn "-Dcapturas=true" test`.
- **MySQL real**. Se verificó la disponibilidad del controlador Connector/J. No se encontró mysqld, servicio asociado ni escucha local en 3306. Quedan pendientes la creación efectiva de barriostock_db y las pruebas de conexión, CRUD y reapertura en MySQL. Los resultados de H2 no acreditan esas comprobaciones.

Este repositorio local documenta un simulacro asistido. No se han publicado cambios ni simulado contribuciones de terceros. Las carpetas .tools y target y el archivo .env se excluyen de Git.
