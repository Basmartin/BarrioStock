# BarrioStock

Aplicación JavaFX de inventario para PYMES de barrio. Simulacro de Programación Orientada a Objetos de Duoc UC. La aplicación utiliza MySQL por JDBC. H2 tiene alcance de prueba en Maven.

## Ejecución en este computador

1. Abre [iniciar-barriostock.bat](iniciar-barriostock.bat) con doble clic. Espera a que se abra JavaFX. El archivo inicia MySQL si hace falta, comprueba la cuenta y ejecuta Maven con la configuración local.
2. Cierra la ventana de BarrioStock al terminar. La base sigue disponible para volver a abrir el programa.
3. Abre [detener-mysql.bat](detener-mysql.bat) para solicitar un apagado ordenado. Espera el mensaje de confirmación.

No se necesita un servicio de Windows. Los BAT aíslan la ruta de módulos y la política de ejecución en su proceso. Se pueden usar directamente los scripts iniciar-mysql.ps1, iniciar-barriostock.ps1 y detener-mysql.ps1 de la carpeta scripts.

## Instalación en una copia nueva

Requiere Windows x64, PowerShell, curl.exe, JDK 21 con JAVA_HOME y acceso a Internet para las descargas iniciales. Desde la raíz del proyecto ejecuta estos comandos una sola vez en una copia sin instancia. Omite el segundo comando si prefieres una base vacía.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\instalar-mysql.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\probar-mysql.ps1 -Caso ejemplos
```

El instalador usa el [ZIP oficial de MySQL Community Server 8.4 LTS](https://dev.mysql.com/downloads/mysql/8.4.html?os=3), paquete Windows 8.4.13.1. Comprueba el SHA-256 fijado en el script y la firma de Oracle de mysqld.exe. Inicializa .tools/instancia, ejecuta [crear.sql](database/crear.sql) y [schema.sql](database/schema.sql), configura la cuenta de aplicación y comprueba las tablas. Si ya existe la instancia, se detiene sin sobrescribirla. Los datos de demostración se insertan mediante Java y JDBC. El cargador omite productos con códigos existentes.

### Configuración local y credenciales

- El servidor escucha únicamente en 127.0.0.1, puerto 3307. El protocolo X está desactivado y se exige TLS. El certificado es autofirmado. La conexión usa sslMode=REQUIRED, que cifra el transporte sin verificar la identidad mediante una autoridad externa.
- El lanzador define BARRIO_DB_URL, BARRIO_DB_USER y BARRIO_DB_PASSWORD para el proceso. Evita ejecutar mvn javafx:run por separado sin configurar las variables. La URL por defecto del proyecto sin lanzador conserva el puerto 3306 para instalaciones externas.
- barriostock@127.0.0.1 puede consultar y registrar proveedores, consultar, insertar y eliminar productos y actualizar sus atributos excepto el código. La cuenta root se reserva para administración. Se generan claves aleatorias, guardadas con DPAPI para la cuenta local. No se pasan como argumentos al cliente de MySQL. El directorio privado tiene permisos restringidos al usuario.
- La distribución, datos, registros, certificados, dependencias y claves quedan en .tools, fuera de Git. No compartas esa carpeta. La configuración contiene rutas absolutas y las claves dependen del perfil de Windows. Antes de trasladar una base con datos propios, conserva una copia lógica de la base. Clonar Git no traslada los datos.
- Si falla el arranque, verifica que 3307 esté libre y revisa localmente .tools/instancia/mysql.err. No publiques el archivo, pues el registro de inicialización contiene la contraseña temporal ya reemplazada. Ante una instalación parcial, conserva el directorio para diagnóstico.

## Actualización de una instalación anterior

Las bases nuevas ya incluyen las reglas de contacto en [schema.sql](database/schema.sql). En la instalación local de este simulacro ya se aplicó la actualización. Para una **base anterior** que aún no tenga proveedor_telefono_formato y proveedor_correo_formato, revisa los contactos y haz un respaldo. Con el servidor portátil iniciado, desde la raíz y con la cuenta de Windows que instaló la instancia, ejecuta una sola vez lo siguiente.

```powershell
. .\scripts\mysql-comun.ps1
Invoke-BarrioSql 'SOURCE database/actualizar-contactos.sql'
```

El script agrega ambos controles en un solo ALTER TABLE. MySQL comprueba las filas existentes y rechaza el cambio si alguna es incompatible. No se sobrescriben productos ni contactos. La aplicación sigue usando su cuenta restringida. La administración de la estructura requiere la cuenta administrativa del instalador.

## Pruebas

```powershell
.\entorno.ps1
mvn verify
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\probar-mysql.ps1
```

El script entorno.ps1 habilita Maven 3.9.11 para la sesión y comprueba el SHA-256 al descargarlo. La caché se encuentra en .tools/repository. Las pruebas necesitan un escritorio gráfico.

- Maven verify ejecuta 16 pruebas habituales de modelo, configuración, H2 y JavaFX. H2 tiene alcance test.
- probar-mysql.ps1 ejecuta tres pruebas adicionales de MySqlIT con MySQL real. Úsalo sobre la demostración inicial, sin ediciones simultáneas. La prueba de reapertura espera ocho productos y 168 unidades. Con otros datos puede fallar esa comprobación. No restablece ni vacía la base.
- Para ejecutar un solo caso usa -Caso flujo, -Caso restricciones o -Caso reapertura. El flujo utiliza PR-9901 y PR-9902 si están libres y prueba una relación inválida con PR-9903 y elimina únicamente sus propias muestras. Las comprobaciones de restricciones usan rollback. Las capturas de reapertura se guardan en target. El caso ejemplos se ejecuta por separado.
- [Informe y capturas reales](docs/verificacion-mysql.md).
- [Ensayo adicional de alta completa](docs/revision/LEEME.md). Se ejecuta por separado en una base vacía del puerto 13307. El formulario registra producto y proveedor, y una segunda conexión comprueba las dos filas y su relación. No se incluye en las 16 pruebas de Maven ni en los 4 casos de MySqlIT.

## Operaciones

- **Nuevo producto** permite seleccionar un proveedor o registrar uno con identificador, nombre, teléfono y correo. Si no hay proveedores, se abre el alta directamente. La transacción revierte ambas inserciones si falla una.
- El código debe tener el formato PR-0001. Es único e inmutable en la aplicación. El producto comienza en REGISTRADO. El precio de compra es positivo y el stock es un entero no negativo.
- **Perecible** requiere fecha válida y temperatura en °C. El precio de venta es el de compra multiplicado por 1,25. **No perecible** requiere envase y meses enteros positivos. Su factor es 1,35.
- **Buscar** filtra al escribir por código, nombre o proveedor. Los indicadores cuentan todos los productos y suman sus unidades, incluso al filtrar. **Actualizar** vuelve a consultar la base.
- **Editar** precarga los datos, permite cambiar el tipo y conserva el código y el estado. **Cambiar estado** permite elegir REGISTRADO, ACTIVO o RETIRADO. **Eliminar** exige confirmación y conserva al proveedor. No se aplican restricciones de transición, descuentos, cupos ni otras variantes.

### Criterios de implementación

Los importes usan BigDecimal con dos decimales y redondeo HALF_UP al calcular la venta. Se acepta coma o punto decimal sin separador de miles. Precio de compra y temperatura admiten hasta 17 dígitos enteros y dos decimales. Se usa el límite físico de −273,15 °C. La fecha puede estar vencida para representar inventario existente. El envase es texto libre. Los campos de texto generales admiten hasta 255 caracteres. El identificador del proveedor se introduce manualmente. Estos criterios técnicos pueden ajustarse si se precisan otras reglas.

### Cómo implementar y comprobar las correcciones

1. **Precio en CLP.** FormularioController.leerDecimal comprueba la cadena antes de crear el BigDecimal. Escribe 1000 para mil pesos. También se aceptan 1000,50 y 1000.50. Entradas como 1.000, 1,000, 1.250,00 y 1000.000 se rechazan por ser ambiguas o superar dos decimales. Producto comprueba la escala sin retirar ceros. Para probarlo, introduce 1.000 y verifica que no se envíe el alta. Corrige a 1000,50 y comprueba que un no perecible se vende en $1.350,68.
2. **Contacto.** Proveedor y los CHECK de MySQL validan el formato. El teléfono admite de 6 a 15 dígitos, un + inicial opcional y un espacio o guion entre grupos. Esta decisión permite conservar los ejemplos de seis dígitos. El correo admite letras ASCII, números y los símbolos habituales de la parte local, sin puntos consecutivos. El dominio requiere etiquetas válidas y terminación alfabética de 2 a 63 caracteres. Se valida la sintaxis, no la existencia de la cuenta. Ensaya con ()1- y a@b..cl. Ambos deben rechazarse.
3. **Errores SQL.** JdbcProductoDao identifica el fallo al insertar proveedor y lo propaga como ProveedorDuplicadoException sin interrumpir la reversión. ProductoRepository distingue un código de producto repetido, un proveedor repetido o inexistente, una restricción de formato, errores de autenticación, permisos y conectividad. No presenta la consulta ni el detalle del motor al usuario.
4. **Última consulta válida.** InventarioController reemplaza la colección y los indicadores solo después de una lectura correcta. Ante un fallo, conserva el filtro y avisa que los datos pueden estar desactualizados. Si la escritura se confirmó antes de fallar la recarga, el mensaje conserva esa confirmación. Pulsa Actualizar al recuperar la conexión. Si nunca cargó datos, la vista muestra que no hay inventario disponible.
5. **Legibilidad.** El formulario pide registrar o editar al Repository. El DAO centraliza el mapeo de cada fila en leerProducto y leerProveedor. La búsqueda compara campos explícitos, sin depender de toString. Se retiró la proyección anterior sin consumidores. El controlador sigue sin ejecutar SQL.

Para practicar, intenta explicar por qué 1.000 perdía su significado antes de comprobar el formato, por qué un proveedor duplicado debe revertir la transacción y por qué una caída de red no debe interpretarse como una lista vacía. Contrasta tus respuestas con ModeloTest, InventarioTest, MensajesSqlTest y VistaTest.

## Arquitectura y defensa

1. Main carga la vista FXML y conecta InventarioController con ProductoRepository. Ambas ventanas comparten inventario.css.
2. FormularioController valida la entrada y construye ProductoPerecible o ProductoNoPerecible. Ambos heredan Producto, que implementa Vendible. La columna de venta invoca calcularPrecioVenta de forma polimórfica.
3. Los controladores delegan la persistencia al repositorio. Las operaciones JDBC se ejecutan en hilos virtuales y los resultados se aplican en el hilo JavaFX.
4. ProductoRepository recibe la interfaz ProductoDao. JdbcProductoDao prepara las sentencias, obtiene conexiones de Conexion, controla transacciones, comprueba filas y cierra los recursos con try-with-resources.
5. La tabla observa una colección filtrada y ordenada. Tras guardar, la vista vuelve a consultar MySQL. Consulta el [modelo entidad–relación en 3FN](database/MER.md) para ver la relación uno a muchos y las restricciones de subtipos.

## Bitácora de práctica

- **Punto de partida**. Se conservó la primera versión en Git. Se había corregido la declaración XML del POM, verificado Java 21 y aislado Maven y sus dependencias. No se cambió el PATH global.
- **Modelo**. Se implementaron clases, interfaz, estados, validaciones y cálculos. El catálogo operativo usa Producto y sus dos subclases.
- **Persistencia**. Se sustituyó el esquema provisional por proveedor y producto, con clave foránea, controles de consistencia y alta transaccional. El antiguo esquema queda disponible en el commit inicial.
- **Interfaz**. Se añadieron indicadores, tabla de siete columnas, formulario dinámico, edición, búsqueda, proveedor y cambio de estado. Se comprobó el inicio con javafx:run y se revisaron capturas de ambas vistas.
- **Verificación final**. Maven clean verify completó 16 pruebas sin fallos ni omisiones. Se ejecutaron 4 de modelo, 8 de JDBC y configuración con H2, 2 de mensajes SQL y 2 de JavaFX. La pérdida de conexión se simuló en el DAO. Surefire mantiene una advertencia de módulo JavaFX sin nombre.
- **MySQL real**. Se instaló el servidor local, se verificaron el esquema, los permisos y TLS y se probaron los lanzadores, la carga inicial, el CRUD, los recargos y la persistencia tras el reinicio.

Este repositorio documenta un simulacro de práctica asistido. Las carpetas .tools y target y el archivo .env se excluyen de Git. La plantilla .env.example solo contiene valores de referencia sin credenciales.
