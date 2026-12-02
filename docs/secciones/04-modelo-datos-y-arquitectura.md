# Modelo de datos y diseño arquitectónico

## Introducción

El módulo de productos y recetas ocupa un lugar central en la solución porque conecta dos mundos que en la pizzería se administraban por separado: el menú que se ofrece al cliente y los insumos que existen físicamente en la bodega. Cada producto declara una receta, y esa receta es la que permite que una venta descuente automáticamente la harina, el queso, la salsa y el empaque que consumió. Por eso, el modelo de datos no puede limitarse a guardar listas de nombres: debe representar con precisión las relaciones, las cantidades y el histórico de lo ocurrido. Este capítulo presenta el diagrama entidad-relación, el diccionario de datos y el análisis de normalización; después explica la arquitectura en capas, la aplicación de los principios SOLID y las decisiones de código limpio y refactorización que sostienen el módulo.

## 1. Modelo entidad-relación

La persistencia del sistema se organiza en seis tablas: `insumos`, `productos`, `lineas_receta`, `ventas`, `detalles_venta` y `movimientos_inventario`. La Figura 1 muestra sus atributos principales y las cardinalidades que los relacionan.

![Figura 1. Diagrama entidad-relación de la base de datos de Pizzería La Bahía](../diagramas/entidad_relacion.png)

*Figura 1. Diagrama entidad-relación del sistema. Elaboración propia con draw.io.*

La relación entre productos e insumos es de muchos a muchos y se resuelve mediante la tabla intermedia `lineas_receta`. Cada fila de esa tabla representa un insumo dentro de la receta de un producto y lleva el atributo `cantidad_por_unidad`, es decir, cuánto consume una sola unidad vendida. Por ejemplo, una pizza hawaiana puede consumir 250 gramos de harina, 150 gramos de queso, 80 mililitros de salsa y una caja. La restricción única sobre la pareja `(producto_id, insumo_id)` impide que una receta repita el mismo insumo, lo que evita ambigüedades al calcular el consumo y obliga a que cualquier corrección se haga sobre la línea existente. Esta decisión también simplifica la regla de disponibilidad: para cada insumo se divide el stock entre la cantidad por unidad y se toma el mínimo, sin tener que sumar líneas duplicadas.

La relación entre ventas y productos también es de muchos a muchos, y se materializa en `detalles_venta`. Cada detalle guarda el producto vendido, la cantidad, el nombre del producto y el precio unitario del momento. Copiar el nombre y el precio es una decisión deliberada: si mañana la pizzería sube el precio de la pizza hawaiana o cambia su nombre comercial, las facturas y los reportes de ventas anteriores deben seguir mostrando exactamente lo que se cobró ese día. El histórico es un hecho consumado y no una vista calculada con los datos actuales. La llave foránea hacia `productos` se conserva para poder rastrear el origen del detalle y para que los reportes puedan agrupar por producto, mientras que los campos copiados preservan la fidelidad del documento original. Esta es una redundancia controlada, explicada con más detalle en la sección de normalización.

La tercera relación relevante es la de `insumos` con `movimientos_inventario`. Cada entrada, venta, anulación o ajuste genera un movimiento inmutable que registra el tipo, la cantidad firmada (positiva si entra, negativa si sale), el saldo resultante, el motivo y la fecha. El campo `venta_id` es opcional y funciona como una referencia lógica a la venta que originó el movimiento; se guarda como un número y no como llave foránea para que el kardex conserve su valor probatorio incluso si en el futuro se separan los módulos o se archivan ventas antiguas. El índice compuesto sobre `insumo_id` y `fecha` acelera la consulta del historial por insumo, que es la operación más frecuente del kardex.

Otras dos decisiones atraviesan el modelo. Primero, las entidades principales usan borrado lógico mediante la columna `activo`: un insumo o un producto que sale del catálogo no se elimina físicamente, porque las ventas y los movimientos históricos lo referencian. Segundo, los estados y tipos se guardan como texto (`VARCHAR`) y no como números, gracias a la anotación `@Enumerated(EnumType.STRING)`, de modo que la base de datos sea legible y resista la incorporación de nuevos valores sin depender de una tabla auxiliar. Estas decisiones priorizan la trazabilidad y la integridad histórica por encima de la mínima ocupación de espacio, un intercambio razonable para el volumen de una pizzería de barrio (Elmasri y Navathe, 2016).

## 2. Diccionario de datos

Las tablas siguientes describen cada columna, su tipo en PostgreSQL, si admite nulos, su papel como clave y su propósito. Los tipos corresponden al mapeo que Hibernate genera a partir de las anotaciones JPA del proyecto; en un despliegue productivo con migraciones versionadas se conservarían exactamente estas definiciones.

### Tabla 1. `insumos`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador del insumo. |
| `nombre` | `VARCHAR(80)` | No | UK | Nombre único; se compara sin distinguir mayúsculas. |
| `categoria` | `VARCHAR(40)` | No | — | Agrupación operativa: Secos, Lácteos, Carnes, Empaques, etc. |
| `unidad` | `VARCHAR(12)` | No | — | Unidad base: `GRAMO`, `MILILITRO` o `UNIDAD`. |
| `cantidad_actual` | `NUMERIC(14,3)` | No | — | Existencias disponibles en la unidad base; nunca negativas. |
| `stock_minimo` | `NUMERIC(14,3)` | No | — | Umbral a partir del cual se genera la alerta de stock bajo (RN-04). |
| `activo` | `BOOLEAN` | No | — | Borrado lógico; los inactivos no se listan ni se usan en recetas nuevas. |
| `actualizado_en` | `TIMESTAMPTZ` | No | — | Fecha y hora de la última modificación del insumo. |

### Tabla 2. `productos`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador del producto. |
| `nombre` | `VARCHAR(80)` | No | UK | Nombre único del producto del menú. |
| `categoria` | `VARCHAR(40)` | No | — | Categoría comercial: Pizzas, Bebidas, Postres, etc. |
| `precio` | `NUMERIC(12,2)` | No | — | Precio de venta vigente; debe ser mayor que cero. |
| `activo` | `BOOLEAN` | No | — | Borrado lógico; un producto inactivo no se puede vender. |

### Tabla 3. `lineas_receta`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador de la línea de receta. |
| `producto_id` | `BIGINT` | No | FK → `productos.id` | Producto al que pertenece la línea. |
| `insumo_id` | `BIGINT` | No | FK → `insumos.id` | Insumo que consume el producto. |
| `cantidad_por_unidad` | `NUMERIC(14,3)` | No | — | Cantidad del insumo que consume una unidad vendida; mayor que cero. |

La pareja `(producto_id, insumo_id)` tiene una restricción única (`UK`) que impide repetir el mismo insumo dentro de una receta.

### Tabla 4. `ventas`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador de la venta. |
| `fecha` | `TIMESTAMPTZ` | No | — | Momento en que se registró la venta. |
| `cajero` | `VARCHAR(80)` | No | — | Nombre del cajero responsable. |
| `estado` | `VARCHAR(12)` | No | — | `CONFIRMADA` o `ANULADA`. |
| `total` | `NUMERIC(12,2)` | No | — | Suma de los subtotales de los detalles. |
| `motivo_anulacion` | `VARCHAR(200)` | Sí | — | Motivo obligatorio cuando la venta se anula; al menos cinco caracteres. |
| `anulada_en` | `TIMESTAMPTZ` | Sí | — | Fecha y hora de la anulación, si ocurrió. |

### Tabla 5. `detalles_venta`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador del detalle. |
| `venta_id` | `BIGINT` | No | FK → `ventas.id` | Venta a la que pertenece la línea. |
| `producto_id` | `BIGINT` | No | FK → `productos.id` | Producto vendido; permite agrupar reportes por producto. |
| `nombre_producto` | `VARCHAR(80)` | No | — | Copia del nombre del producto en el momento de la venta. |
| `cantidad` | `INTEGER` | No | — | Unidades vendidas; mayor que cero. |
| `precio_unitario` | `NUMERIC(12,2)` | No | — | Copia del precio cobrado en el momento de la venta. |

El subtotal no se almacena porque es un valor derivado de `cantidad × precio_unitario`; calcularlo en el dominio evita inconsistencias y cumple con la primera forma normal.

### Tabla 6. `movimientos_inventario`

| Columna | Tipo PostgreSQL | Nulo | Clave | Descripción |
|---|---|---|---|---|
| `id` | `BIGSERIAL` | No | PK | Identificador del movimiento. |
| `insumo_id` | `BIGINT` | No | FK → `insumos.id` | Insumo afectado. |
| `tipo` | `VARCHAR(12)` | No | — | `INICIAL`, `ENTRADA`, `VENTA`, `ANULACION` o `AJUSTE`. |
| `cantidad` | `NUMERIC(14,3)` | No | — | Cantidad firmada: positiva si entra, negativa si sale. |
| `saldo` | `NUMERIC(14,3)` | No | — | Existencias resultantes después del movimiento. |
| `motivo` | `VARCHAR(200)` | No | — | Explicación legible del cambio. |
| `venta_id` | `BIGINT` | Sí | — | Referencia lógica a la venta relacionada, si aplica. |
| `fecha` | `TIMESTAMPTZ` | No | — | Momento exacto del movimiento. |

La tabla tiene un índice sobre `(insumo_id, fecha)` para resolver con rapidez el kardex de un insumo.

Los tipos elegidos no son accidentales. `BIGSERIAL` permite que la base genere identificadores sin coordinación entre procesos; `NUMERIC(14,3)` admite gramos y mililitros con tres decimales sin los errores de redondeo de los tipos de punto flotante; `NUMERIC(12,2)` es el formato natural para pesos colombianos con centavos, aunque el negocio trabaje habitualmente con valores enteros; y `TIMESTAMPTZ` conserva el instante absoluto con zona horaria, lo que evita ambigüedades cuando el servidor se ejecuta en UTC y los usuarios están en `America/Bogota` (PostgreSQL Global Development Group, 2024).

## 3. Normalización

El modelo cumple la primera forma normal porque todos los atributos son atómicos y no existen grupos repetidos. Una tentación frecuente en sistemas de inventario es guardar la receta como una lista de texto dentro de `productos`, por ejemplo una columna con "harina:250; queso:150". Esa solución habría violado la 1FN y habría hecho imposibles las consultas de disponibilidad. En su lugar, cada insumo de la receta es una fila independiente en `lineas_receta`, y cada producto vendido es una fila en `detalles_venta`.

La segunda forma normal se satisface porque las tablas tienen llaves primarias simples y subrogadas, y los atributos descriptivos dependen de la llave completa. En `lineas_receta`, la cantidad por unidad depende de la pareja producto-insumo, no de uno solo de ellos; en `detalles_venta`, la cantidad y el precio dependen de la venta y del producto. No hay dependencias parciales porque no se usan llaves primarias compuestas: la restricción única de la pareja actúa como llave de negocio, mientras que el `id` subrogado simplifica las referencias y el mapeo JPA.

La tercera forma normal se cumple en las entidades operativas: el precio del producto vive únicamente en `productos`, el nombre del insumo únicamente en `insumos` y el total de la venta se deriva de sus detalles. No hay atributos que dependan de otro atributo no clave. La excepción deliberada es la copia de `nombre_producto` y `precio_unitario` en `detalles_venta`. Desde una lectura estricta sería redundancia, pero no es una violación de la 3FN: esos valores no pretenden describir al producto actual, sino documentar un hecho histórico. Si se consultaran siempre desde `productos`, una actualización de precio reescribiría el pasado y los reportes dejarían de cuadrar con el dinero realmente recaudado. La redundancia es, entonces, controlada y justificada por el requisito de auditabilidad, un patrón habitual en sistemas de facturación (Elmasri y Navathe, 2016).
