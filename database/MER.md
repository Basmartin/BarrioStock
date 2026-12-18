# BarrioStock · Modelo entidad–relación

```mermaid
erDiagram
    proveedor ||--o{ producto : suministra
    proveedor {
        varchar identificador PK
        varchar nombre
        varchar telefono
        varchar correo
    }
    producto {
        varchar codigo PK
        varchar nombre
        decimal precio_compra
        int stock
        varchar estado
        varchar proveedor_id FK
        date fecha_vencimiento
        decimal temperatura
        varchar tipo_envase
        int meses_conservacion
    }
```

Cada producto pertenece a un proveedor. Un proveedor puede suministrar varios productos y conservarse al eliminar el último. Las claves son simples. Los datos de contacto dependen solo del identificador del proveedor. Los atributos del producto dependen de su código. Esta separación evita dependencias parciales y transitivas (3FN).

La jerarquía se representa en una tabla. La restricción atributos_tipo exige exactamente un par completo de atributos específicos. La presencia de fecha_vencimiento identifica al perecible. Se derivan el tipo y el precio de venta al leer, sin duplicarlos en la base.
