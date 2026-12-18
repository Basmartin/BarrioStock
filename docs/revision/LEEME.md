# Anexo de auditoría de BarrioStock

La revisión final incorpora las correcciones y los anexos después de los diez commits originales, que terminan en 32680ed. Para verificar la integridad y consultar autores y fechas, ejecuta git fsck --full y git log --all --format=fuller. El ZIP de revisión incluye la carpeta .git con el historial y excluye los registros locales.

## Reconstrucción en otro equipo

Extrae la carpeta completa, incluidos .git, .gitignore y .mvn. Sigue la sección «Instalación en una copia nueva» del README antes de usar el BAT. Usa Windows x64, PowerShell, curl.exe y un JDK 21 con JAVA_HOME. Se requiere acceso a Internet para descargar Maven, dependencias y la distribución oficial de MySQL. Deja libre el puerto local 3307. Los scripts generan credenciales nuevas para el usuario local y crean el esquema. La plantilla vacía es una referencia para instalaciones manuales.

El comando mvn verify tras ejecutar entorno.ps1 comprueba la compilación y las pruebas ordinarias sin depender del servidor. Las pruebas MySQL se ejecutan por separado sobre la demostración descrita en el README.

## Prueba adicional de alta desde JavaFX

Se utilizó una instancia local independiente de MySQL 8.4 con TLS en 127.0.0.1, puerto 13307. El esquema barriostock_db estaba vacío. La prueba accionó Nuevo producto, seleccionó No perecible, completó los campos de producto y proveedor y pulsó Guardar producto. Solo se usó SQL de lectura en las verificaciones de esta prueba.

La ventana mostró un producto con 14 unidades y un precio de venta de $1.620, correspondiente a $1.200 más 35 %. Tras cerrar la ventana se abrió una conexión JDBC nueva que comprobó el producto PR-0821, su estado REGISTRADO, el proveedor REV-01, los atributos específicos y la relación entre ambas filas. La prueba pasó sin errores. No se insertaron datos en la instancia habitual.

- [Formulario antes del alta](alta-formulario.png)
- [Inventario tras guardar](alta-resultado.png)
- [Código de la prueba adicional](AltaRevisionIT.java)

Para reproducir exclusivamente esta comprobación, trabaja en una copia desechable y vacía. Antes de instalar, cambia el puerto 3307 a 13307 en scripts/mysql-comun.ps1 de esa copia. Ejecuta el instalador sin cargar ejemplos. Copia AltaRevisionIT.java junto a VistaTest.java en src/test/java/com/barriostock y ejecuta desde la raíz en PowerShell.

~~~powershell
.\entorno.ps1
. .\scripts\mysql-comun.ps1
Set-BarrioEntorno
try { mvn "-Dtest=AltaRevisionIT" "-Dcapturas=true" test }
finally { Remove-Item Env:BARRIO_DB_PASSWORD -ErrorAction SilentlyContinue }
.\scripts\detener-mysql.ps1
~~~

La prueba exige que ambas tablas estén vacías y deja las dos filas de demostración en esa instancia. Los archivos de datos se excluyen del ZIP.
