# Requisitos y casos de uso

## 1. Elicitación de requisitos

La elicitación se realizó tomando como referencia el funcionamiento cotidiano de Pizzería La Bahía, un negocio de barrio de Cartagena que administra sus insumos mediante hojas de papel. Se combinaron tres técnicas: entrevista semiestructurada a la dueña, observación del proceso de caja y cocina, y revisión de los registros físicos de inventario. La combinación fue importante porque cada técnica mostró una parte distinta del problema: la entrevista permitió conocer las expectativas del negocio, la observación evidenció los pasos reales y la revisión documental mostró las inconsistencias acumuladas.

En la entrevista, la dueña explicó que necesita saber cuánto queso, harina, salsa y demás insumos quedan antes de aceptar pedidos. También indicó que el problema no consiste solamente en registrar compras: cuando se vende una pizza, el consumo de ingredientes no queda asociado de forma confiable a la venta. Por esta razón, al final del día aparecen diferencias entre lo que se cree que debería existir y lo que realmente hay. La entrevistada priorizó tres capacidades: registrar entradas de mercancía, consultar alertas de stock bajo y conservar un historial que permita explicar cada cambio.

La observación del proceso en caja y cocina mostró que el cajero registra el pedido, cocina prepara el producto y posteriormente alguien actualiza las hojas, si el tiempo lo permite. Este orden produce retrasos y deja espacio para omisiones. Además, los nombres de los insumos no siempre se escriben igual; una hoja puede decir “mozzarella” y otra “queso mozzarella”. La solución debe usar identificadores y nombres únicos, de modo que el sistema no cree dos insumos que representan lo mismo.

Finalmente, la revisión de las hojas de inventario permitió identificar entradas sin factura, ajustes sin motivo, cantidades negativas imposibles de justificar y ausencia de un historial cronológico. A partir de estos hallazgos se definió un kardex con tipo de movimiento, cantidad, saldo, motivo, fecha y, cuando corresponda, referencia a una venta. La especificación se organizó en una API REST JSON porque los módulos de insumos, productos y ventas deben integrarse sin depender de una interfaz concreta.

## 2. Requisitos funcionales

| ID | Nombre | Descripción | Prioridad | Módulo |
|---|---|---|---|---|
| RF-01 | Crear insumo | Registrar nombre, categoría, unidad, cantidad inicial y stock mínimo. | Must | Insumos |
| RF-02 | Listar insumos | Consultar insumos activos ordenados por nombre. | Must | Insumos |
| RF-03 | Consultar insumo | Obtener el estado actual de un insumo por identificador. | Must | Insumos |
| RF-04 | Actualizar insumo | Cambiar datos descriptivos y stock mínimo sin alterar el historial. | Should | Insumos |
| RF-05 | Desactivar insumo | Realizar borrado lógico para conservar trazabilidad. | Must | Insumos |
| RF-06 | Registrar entrada | Sumar mercancía y dejar un movimiento de tipo ENTRADA con motivo. | Must | Insumos |
| RF-07 | Ajustar inventario | Fijar la existencia al resultado de un conteo físico y registrar la diferencia. | Must | Insumos |
| RF-08 | Consultar kardex | Mostrar los movimientos de un insumo del más reciente al más antiguo. | Must | Insumos |
| RF-09 | Ver alertas | Listar insumos activos cuya cantidad sea menor o igual al mínimo. | Must | Insumos |
| RF-10 | Gestionar productos y recetas | Crear productos, definir recetas y administrar su estado. | Must | Productos |
| RF-11 | Consultar disponibilidad | Calcular cuántas unidades pueden elaborarse según el insumo limitante. | Should | Productos |
| RF-12 | Registrar, anular y resumir ventas | Registrar ventas, descontar recetas, devolver consumos al anular y consultar el resumen diario. | Must | Ventas |

## 3. Requisitos no funcionales

| ID | Requisito | Criterio de aceptación |
|---|---|---|
| RNF-01 | Rendimiento | Las consultas habituales deben responder en menos de 500 ms bajo una carga normal de la pizzería. |
| RNF-02 | Disponibilidad | El servicio debe poder ejecutarse como contenedor y reiniciarse sin perder los datos persistidos en PostgreSQL. |
| RNF-03 | Seguridad de entradas | Los DTO deben validar campos obligatorios, tamaños y cantidades positivas antes de llegar al servicio. |
| RNF-04 | Mantenibilidad | La solución debe separar controlador, servicio, repositorio, dominio, DTO y mapper, aplicando responsabilidades claras. |
| RNF-05 | Portabilidad | Docker Compose debe permitir levantar la API y PostgreSQL con una configuración reproducible. |
| RNF-06 | Usabilidad de la API | Las respuestas deben usar JSON consistente y Swagger debe describir endpoints, parámetros y ejemplos. |
| RNF-07 | Integridad | Las operaciones de venta, descuento y anulación deben ejecutarse dentro de transacciones. |
| RNF-08 | Verificabilidad | Deben existir pruebas JUnit, Mockito y MockMvc para reglas críticas y respuestas HTTP. |

## 4. Reglas de negocio

| Regla | Explicación |
|---|---|
| RN-01 | El stock nunca puede quedar negativo; si una salida supera la existencia, se rechaza con 409. |
| RN-02 | Una venta descuenta todos sus insumos en una única transacción; si falla uno, se rechaza completa. |
| RN-03 | Una venta solo puede anularse una vez y exige un motivo de al menos cinco caracteres. |
| RN-04 | Existe alerta cuando la cantidad actual es menor o igual al stock mínimo. |
| RN-05 | Un producto inactivo o sin receta no puede venderse. |
| RN-06 | Los nombres de insumos y productos son únicos sin distinguir mayúsculas y minúsculas. |
| RN-07 | Todo cambio de stock produce un registro en el kardex. |
| RN-08 | Una entrada de mercancía debe ser estrictamente mayor que cero. |
| RN-09 | La disponibilidad se obtiene del mínimo entre stock dividido por cantidad de receta. |

## 5. Diagrama de casos de uso

**Figura 1. Diagrama de casos de uso de Pizzería La Bahía.** El diagrama identifica a los actores que consultan o modifican la operación y muestra que registrar una venta incluye descontar inventario. La anulación se modela como una extensión de la consulta de la venta, porque parte de una venta existente y agrega el flujo de devolución.

El archivo fuente se encuentra en `docs/diagramas/casos_de_uso.puml`; la versión PNG debe generarse con PlantUML antes de la entrega visual del grupo.

## 6. Especificación de casos de uso

### CU-01 Registrar venta

| Elemento | Especificación |
|---|---|
| Actor | Cajero(a) |
| Precondiciones | El producto está activo, tiene receta y existe stock suficiente. |
| Flujo principal | 1. El cajero envía productos y cantidades. 2. El sistema valida cada producto. 3. Calcula consumos de la receta. 4. Bloquea los insumos. 5. Descuenta y registra movimientos VENTA. 6. Guarda la venta y devuelve total y detalles. |
| Flujos alternos | Si un producto no es vendible, responde 422. Si un insumo no alcanza, responde 409 y revierte toda la transacción. |
| Postcondiciones | Venta CONFIRMADA, stock actualizado y kardex trazable. |
| Reglas | RN-01, RN-02, RN-05 y RN-07. |

### CU-02 Registrar entrada de mercancía

| Elemento | Especificación |
|---|---|
| Actor | Administrador(a) |
| Precondiciones | El insumo existe y la cantidad es mayor que cero. |
| Flujo principal | 1. El administrador selecciona el insumo. 2. Envía cantidad y motivo. 3. El sistema bloquea el registro. 4. Suma la cantidad. 5. Guarda movimiento ENTRADA. 6. Devuelve el nuevo saldo. |
| Flujos alternos | Cantidad cero o negativa produce 400. Id inexistente produce 404. |
| Postcondiciones | Stock aumentado y movimiento disponible en el kardex. |
| Reglas | RN-07 y RN-08. |

### CU-03 Anular venta

| Elemento | Especificación |
|---|---|
| Actor | Cajero(a) o Administrador(a) |
| Precondiciones | La venta existe y está CONFIRMADA. |
| Flujo principal | 1. El actor consulta la venta. 2. Envía un motivo válido. 3. El sistema verifica que no esté anulada. 4. Devuelve al inventario los consumos originales. 5. Registra movimientos ANULACION. 6. Cambia el estado a ANULADA. |
| Flujos alternos | Venta inexistente produce 404; venta ya anulada o motivo inválido produce 422. |
| Postcondiciones | Venta ANULADA, stock compensado y motivo almacenado. |
| Reglas | RN-03 y RN-07. |

## 7. Historias de usuario del módulo

**HU-01 — Alta de insumo.** Como administrador, quiero crear un insumo con unidad y stock mínimo para controlar existencias. Criterios: devuelve 201, rechaza campos inválidos con 400, evita nombres duplicados con 409 y registra la cantidad inicial como INICIAL.

**HU-02 — Entrada de compra.** Como administrador, quiero registrar una entrada con motivo para actualizar el stock y justificar la compra. Criterios: suma una cantidad positiva, conserva el saldo en el movimiento y permite consultar el kardex.

**HU-03 — Conteo físico.** Como administrador, quiero ajustar el inventario según un conteo para corregir diferencias. Criterios: fija la cantidad contada, registra la diferencia con signo y conserva el motivo.

**HU-04 — Alerta de stock.** Como encargado de cocina, quiero consultar insumos bajo el mínimo para anticipar compras. Criterios: devuelve solo activos con cantidad menor o igual al mínimo y no altera existencias.

**HU-05 — Trazabilidad.** Como dueña, quiero consultar el kardex para explicar cada cambio de inventario. Criterios: ordena por fecha descendente e incluye tipo, cantidad, saldo, motivo y venta relacionada cuando exista.

## 8. Referencias usadas

IEEE. (1998). *IEEE Std 830-1998: Recommended practice for software requirements specifications*.

Pressman, R. S., & Maxim, B. R. (2020). *Software engineering: A practitioner's approach* (9th ed.). McGraw-Hill.

Sommerville, I. (2016). *Software engineering* (10th ed.). Pearson.

Spring. (2024). *Spring Boot reference documentation*. https://docs.spring.io/spring-boot/documentation.html
