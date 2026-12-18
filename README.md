# BarrioStock

Simulacro de inventario para PYMES de barrio. Primera versión de consulta y eliminación.

## PowerShell en la raíz del proyecto

```powershell
.\entorno.ps1
mvn -v
mvn clean verify
mvn javafx:run
```

Ejecuta el script una vez por terminal. Solo modifica el PATH del proceso actual. Si falta Maven, descarga la distribución oficial 3.9.11 y comprueba su SHA-256. Requiere JDK 21 y conexión a Maven Central para las descargas iniciales. La caché se guarda en .tools/repository mediante .mvn/maven.config. Si PowerShell bloquea el script y ya existe .tools, puedes ejecutar directamente `.\.tools\apache-maven-3.9.11\bin\mvn.cmd javafx:run`.

## MySQL

La ventana abre sin credenciales y avisa que el inventario no está disponible. No genera productos ficticios ni usa una base alternativa. En un servidor MySQL disponible, selecciona un esquema vacío de práctica llamado barriostock y ejecuta [schema.sql](database/schema.sql) una vez. Para la aplicación usa una cuenta con SELECT sobre las cuatro tablas y DELETE en producto. En la misma terminal, antes de iniciar la aplicación, puedes indicar la conexión así

```powershell
$env:BARRIO_DB_URL = 'jdbc:mysql://localhost:3306/barriostock?connectTimeout=4000&socketTimeout=8000'
$credencial = Get-Credential -Message 'Cuenta MySQL de práctica'
$env:BARRIO_DB_USER = $credencial.UserName
$env:BARRIO_DB_PASSWORD = $credencial.GetNetworkCredential().Password
try { mvn javafx:run } finally { Remove-Item Env:BARRIO_DB_PASSWORD }
```

La URL indicada es la predeterminada. Las variables se leen al iniciar. Usa solo datos ficticios. La eliminación confirmada es permanente. La tabla vacía es esperable hasta disponer de datos de práctica.

## Bitácora del 18 de diciembre de 2026

1. La carpeta contenía el POM y directorios vacíos, sin repositorio Git. Java y javac ya apuntaban a Temurin 21.0.13.1. PowerShell no encontraba mvn. Se verificó el SHA-512 de Apache Maven y se aisló su caché para evitar el acceso denegado a C:\.m2. Sin cambios globales.
2. Maven rechazó el salto de línea anterior a la declaración XML. Se conservó el original en .tools/pom.original.xml y se corrigió el POM manteniendo JavaFX 21.0.6, Connector/J 9.2.0 y la clase principal. Se añadieron JUnit, Surefire y H2 para pruebas.
3. Se revisaron el caso y la pauta DSY1102. La ficha está vacía. MotorSur es un ejemplo ajeno al inventario. Ninguna variante R1–R4 o I1–I4 se ha asignado.
4. Main carga FXML y conecta InventarioController con ProductoRepository. El repositorio recibe ProductoDao. JdbcProductoDao abre y cierra recursos por operación con try-with-resources. La consulta sin parámetros externos produce objetos ResumenProducto. La búsqueda filtra una colección observable local. La eliminación usa un parámetro y comprueba la fila afectada. Las operaciones JDBC se ejecutan fuera del hilo gráfico.
5. Se verificó la apertura de la ventana con Maven. Cuatro pruebas de JUnit pasaron, incluidas la carga de FXML y CSS y la ejecución del script mediante H2 en modo MySQL exclusivamente en pruebas. JavaFX mostró una advertencia de módulo sin nombre en Surefire. No se detectó un servicio MySQL ni escucha local en 3306. Falta verificar conexión, persistencia tras reinicio y el flujo de confirmación interactivo con MySQL.

## Seguimiento de requisitos

| Alcance | Avance |
| --- | --- |
| C1–C3 y EA1 | Falta definir dos o más tipos, sus datos comunes y propios, rangos, comportamiento compartido y fórmulas. Después se podrán implementar la clase abstracta, las subclases y el cálculo polimórfico. |
| C4–C8 | Relación 1 a muchos, clave primaria y orden de estados modelados. Pendientes la entidad concreta, sus datos, el formato del código, tres o más estados ordenados y validaciones. |
| RF1, RF4 y RF6 | Pendientes el formulario secundario de alta y edición, la asociación o creación de entidad, el código inmutable y los campos por tipo. |
| RF2 y RF3 | Tabla ordenable y búsqueda inmediata por código o dato relacionado. Falta el valor calculado. |
| RF5 y RF7 | Confirmación de eliminación y hoja CSS compartida. |
| RF8 y EA3 | Consulta y eliminación JDBC implementadas. Faltan inserción, actualización y validación en MySQL real. |

### Modelo relacional provisional

```mermaid
erDiagram
    entidad ||--o{ producto : agrupa
    tipo ||--o{ producto : clasifica
    estado ||--o{ producto : describe
    entidad {
        BIGINT id PK
        VARCHAR dato
    }
    tipo {
        BIGINT id PK
        VARCHAR nombre UK
    }
    estado {
        BIGINT id PK
        VARCHAR nombre UK
        INT orden UK
    }
    producto {
        VARCHAR codigo PK
        BIGINT tipo_id FK
        BIGINT entidad_id FK
        BIGINT estado_id FK
    }
```

Los nombres genéricos, las claves técnicas y las longitudes SQL son provisionales. El esquema separa los catálogos y evita duplicar el dato relacionado. Revisar la tercera forma normal al incorporar los campos definitivos.

### Contexto académico

La pauta reserva 40 % al trabajo grupal y 60 % a la defensa individual. Para practicar la defensa de hasta diez minutos conviene seguir una operación desde el evento FXML hasta JDBC y explicar el retorno a la tabla. La evaluación formal exige aprobación escrita, trabajo propio sin IA, historial colaborativo real, invitación al docente y entrega en AVA del repositorio y ZIP con historial, script y MER, excluyendo dependencias y compilación. Este simulacro asistido no es una entrega académica. No se creó un remoto ni se simularon contribuciones. Excluir .tools y target al empaquetar.
