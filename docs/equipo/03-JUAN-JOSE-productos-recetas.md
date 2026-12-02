# Tarea de **Juan José Puello Valdez** — Módulo de Productos y Recetas

> Lee primero `00-LEEME-PRIMERO-EQUIPO.md` (contexto, entidades, convenciones, git).
> Dale a tu IA **los dos archivos** y pégale el *prompt sugerido* del final.

Rama: **`feature/productos`** · Endpoint base: **`/api/v1/productos`** · Paquete: `co.labahia.api`

## 1. Qué te toca

1. **Código** del módulo de productos del menú y sus recetas (DTOs, mapper, servicio, controlador).
2. **Pruebas JUnit** (unitarias con Mockito + de controlador con MockMvc).
3. **Peticiones Postman** de tu módulo.
4. **Sección del documento:** **diagrama entidad-relación**, diccionario de datos, **diseño arquitectónico**, SOLID, código limpio y refactorización.

## 2. Archivos que debes crear (solo estos)

```
src/main/java/co/labahia/api/
├── dto/ProductoDtos.java
├── mapper/ProductoMapper.java
├── service/ProductoService.java
├── service/impl/ProductoServiceImpl.java
└── controller/ProductoController.java
src/test/java/co/labahia/api/
├── service/ProductoServiceImplTest.java
└── controller/ProductoControllerTest.java
postman/productos.postman_collection.json
docs/secciones/04-modelo-datos-y-arquitectura.md
docs/diagramas/entidad_relacion.png   (+ .puml / .drawio)
docs/diagramas/arquitectura_capas.png (+ .puml / .drawio)
```

## 3. DTOs (`dto/ProductoDtos.java`, clase `final` con records internos)

```java
public record LineaRecetaRequest(@NotNull Long insumoId,                 // 1
                                 @NotNull @Positive BigDecimal cantidadPorUnidad)  // 150
public record CrearProductoRequest(
    @NotBlank @Size(max = 80) String nombre,      // "Pizza Hawaiana mediana"
    @NotBlank @Size(max = 40) String categoria,   // "Pizzas"
    @NotNull @Positive BigDecimal precio,         // 32000
    @NotEmpty(message = "la receta debe tener al menos un insumo") List<@Valid LineaRecetaRequest> receta)
public record ActualizarProductoRequest(@NotBlank @Size(max=80) String nombre,
    @NotBlank @Size(max=40) String categoria, @NotNull @Positive BigDecimal precio,
    @NotEmpty List<@Valid LineaRecetaRequest> receta)
public record LineaRecetaResponse(Long insumoId, String insumo, String unidad, BigDecimal cantidadPorUnidad)
public record ProductoResponse(Long id, String nombre, String categoria, BigDecimal precio, boolean activo,
                               List<LineaRecetaResponse> receta)
/** Cuántas unidades se pueden preparar con el inventario actual (RN-09). */
public record DisponibilidadResponse(Long productoId, String producto, long unidadesPosibles, String insumoLimitante)
```
Pon `@Schema(example = "...")` en los campos. `mapper/ProductoMapper.java`: clase `final` con `toResponse(Producto)`.

## 4. Servicio

```java
public interface ProductoService {
    ProductoResponse crear(CrearProductoRequest request);
    List<ProductoResponse> listar();              // activos, por nombre
    ProductoResponse obtener(Long id);
    ProductoResponse actualizar(Long id, ActualizarProductoRequest request);
    void desactivar(Long id);                     // borrado lógico
    DisponibilidadResponse disponibilidad(Long id);
}
```

Reglas de implementación (`ProductoServiceImpl`, `@Service`, depende de `ProductoRepository` e `InsumoRepository`):
- `crear`: nombre duplicado (`existsByNombreIgnoreCase`) → `RecursoDuplicadoException` (RN-06).
  Construye las `LineaReceta` buscando cada insumo por id (si no existe → `RecursoNoEncontradoException("Insumo", id)`;
  si está inactivo → `ReglaNegocioException`). Llama `producto.definirReceta(lineas)` y guarda.
- `actualizar`: duplicado con `existsByNombreIgnoreCaseAndIdNot`; `actualizarDatos(...)` + `definirReceta(...)`.
- `disponibilidad` (RN-09): para cada línea de la receta, `unidades = floor(insumo.cantidadActual / cantidadPorUnidad)`;
  el resultado es el **mínimo**, e `insumoLimitante` es el nombre del insumo que da ese mínimo.
  Usa `BigDecimal.divide(x, 0, RoundingMode.FLOOR)`.
- Extrae la construcción de la receta a un método privado (`construirReceta(List<LineaRecetaRequest>)`) para no repetir código entre crear y actualizar (refactorización: *Extract Method*).
- `@Transactional` / `@Transactional(readOnly = true)`, inyección por constructor.

## 5. Controlador (`ProductoController`, `@RestController @RequestMapping("/api/v1/productos")`, `@Tag`)

| Método | Ruta | Llama a | Respuesta |
|---|---|---|---|
| POST | `/` | `crear` | **201** + `Location` |
| GET | `/` | `listar` | 200 |
| GET | `/{id}` | `obtener` | 200 / 404 |
| PUT | `/{id}` | `actualizar` | 200 |
| DELETE | `/{id}` | `desactivar` | **204** |
| GET | `/{id}/disponibilidad` | `disponibilidad` | 200 |

`@Valid @RequestBody` y `@Operation(summary = "...")` en cada método. Depende de la interfaz `ProductoService`.

## 6. Pruebas JUnit (mínimo 9)

`ProductoServiceImplTest` (Mockito):
1. crear producto con receta válida lo guarda con sus líneas.
2. crear con nombre repetido → `RecursoDuplicadoException`.
3. crear con un insumo inexistente → `RecursoNoEncontradoException`.
4. receta que repite un insumo → `ReglaNegocioException`.
5. disponibilidad devuelve el mínimo y el insumo limitante (ej.: harina alcanza para 10, queso para 4 → 4, "Queso").
6. disponibilidad con un insumo en 0 → 0 unidades.
7. desactivar deja `activo = false`.

`ProductoControllerTest` (`@WebMvcTest` + `@MockBean`):
8. POST válido → 201.
9. POST con receta vacía → 400.
10. GET `/{id}/disponibilidad` → 200 con el JSON esperado.

Correr: `mvn test` (todo en verde antes del PR).

## 7. Postman (`postman/productos.postman_collection.json`)

Carpeta **"Productos"**, variable `{{baseUrl}} = http://localhost:8080/api/v1`. Peticiones: crear (con receta
de 2–3 insumos que existan en los datos iniciales), listar, obtener, actualizar receta, disponibilidad,
desactivar; errores: nombre duplicado (409), receta vacía (400), insumo inexistente (404). *Tests* con
`pm.response.to.have.status(...)` y guardar `productoId`. Exportar v2.1. Capturas en `docs/capturas/productos-*.png`.

## 8. Tu sección del documento (`docs/secciones/04-modelo-datos-y-arquitectura.md`, ≥ 1300 palabras)

1. **Modelo entidad-relación** (Figura) con las 6 tablas: `insumos`, `productos`, `lineas_receta`, `ventas`,
   `detalles_venta`, `movimientos_inventario`. Cardinalidades:
   - producto 1 — N lineas_receta N — 1 insumo (relación muchos-a-muchos con atributo `cantidad_por_unidad`)
   - venta 1 — N detalles_venta N — 1 producto
   - insumo 1 — N movimientos_inventario (con `venta_id` opcional)
   Explica por qué `detalles_venta` copia `nombre_producto` y `precio_unitario` (el histórico no cambia si sube el precio).
2. **Diccionario de datos**: una tabla por entidad (columna, tipo PostgreSQL, nulo, clave, descripción). Los tipos
   salen de las entidades del 00: `BIGSERIAL` ids, `VARCHAR(80)` nombres, `NUMERIC(14,3)` cantidades,
   `NUMERIC(12,2)` dinero, `TIMESTAMPTZ` fechas, enums como `VARCHAR`.
3. **Normalización** (1FN, 2FN, 3FN) aplicada al modelo, en prosa.
4. **Diseño arquitectónico** (Figura): arquitectura en **capas** — Controller (REST/JSON) → Service (interfaces) →
   Service Impl (reglas, transacciones) → Repository (Spring Data JPA) → PostgreSQL; DTO + Mapper; dominio rico
   (las reglas que protegen el estado viven en las entidades); `GlobalExceptionHandler` transversal.
   Justifica por qué capas y no otro estilo (comparación breve con hexagonal/microservicios).
5. **Principios SOLID** con un ejemplo real del código para cada letra:
   S: `InsumoService` (catálogo) ≠ `InventarioService` (stock); O: nuevas reglas sin tocar controladores;
   L: implementaciones intercambiables de las interfaces; I: `MovimientoStockService` (Ventas solo ve lo que usa);
   D: los controladores dependen de interfaces inyectadas por constructor.
6. **Código limpio y refactorización**: nombres con intención, métodos cortos, sin duplicación, manejo
   centralizado de errores; describe 2 refactorizaciones concretas (p. ej. *Extract Method* en `construirReceta`,
   mover validaciones a la entidad).
7. **Referencias usadas** (APA 7), p. ej.: Martin, R. C. (2008). *Clean code*. Prentice Hall;
   Martin, R. C. (2017). *Clean architecture*. Prentice Hall; Fowler, M. (2018). *Refactoring* (2nd ed.). Addison-Wesley;
   Elmasri, R., & Navathe, S. B. (2016). *Fundamentals of database systems* (7th ed.). Pearson.

## 9. Plan EXACTO de commits (13 commits, en este orden)

**Antes de empezar (una sola vez):**
```bash
git config --global user.name  "Juan José Puello Valdez"
git config --global user.email "<el correo de TU cuenta de GitHub>"
git clone https://github.com/jquinteroh2-ops/underwater-pizzeria-api.git
cd underwater-pizzeria-api
git checkout -b feature/productos
mvn -q compile        # la base debe compilar antes de tocar nada
```

**Rutina de CADA commit** (no saltarse la verificación):
```bash
<verificación del commit>            # si falla, se corrige ANTES de hacer commit
git add <solo los archivos del commit>
git commit -m "<mensaje exacto>"
git push -u origin feature/productos # push después de cada commit
```
Reglas: un commit = solo los archivos indicados · mensajes **exactos** de la tabla · **sin** líneas
`Co-Authored-By` ni menciones a IA · nunca `git push --force` · nunca commitear `target/`.

| # | Archivos (crear o modificar) | Qué contiene | Verificación | Mensaje del commit |
|---|---|---|---|---|
| 1 | `src/main/java/co/labahia/api/dto/ProductoDtos.java` | Los 6 records de la §3 con validaciones y `@Schema` | `mvn -q compile` | `feat(productos): DTOs de productos, recetas y disponibilidad` |
| 2 | `mapper/ProductoMapper.java` | `toResponse(Producto)` con sus líneas de receta | `mvn -q compile` | `feat(productos): mapper de producto y receta a DTO` |
| 3 | `service/ProductoService.java` | Interfaz de la §4 con Javadoc | `mvn -q compile` | `feat(productos): interfaz del servicio de productos` |
| 4 | `service/impl/ProductoServiceImpl.java` | `crear`, `listar`, `obtener` + método privado `construirReceta` (los demás métodos lanzan `UnsupportedOperationException` por ahora) | `mvn -q compile` | `feat(productos): crear y consultar productos con receta` |
| 5 | `src/test/.../service/ProductoServiceImplTest.java` | Pruebas 1–4 de la §6 | `mvn -q test` | `test(productos): pruebas de creación de productos y recetas` |
| 6 | `service/impl/ProductoServiceImpl.java` | `actualizar` y `desactivar` reutilizando `construirReceta` (refactorización *Extract Method*) | `mvn -q test` | `refactor(productos): reutilizar construcción de receta al actualizar` |
| 7 | `service/impl/ProductoServiceImpl.java` | `disponibilidad` (RN-09, `RoundingMode.FLOOR`, insumo limitante) | `mvn -q compile` | `feat(productos): cálculo de disponibilidad según inventario` |
| 8 | `ProductoServiceImplTest.java` | Pruebas 5–7 de la §6 | `mvn -q test` | `test(productos): pruebas de disponibilidad y desactivación` |
| 9 | `controller/ProductoController.java` | Los 6 endpoints de la §5 | `mvn -q compile` y `docker compose up --build` → probar en Swagger | `feat(productos): controlador REST /api/v1/productos` |
| 10 | `src/test/.../controller/ProductoControllerTest.java` | Pruebas 8–10 de la §6 | `mvn -q test` (todo en verde) | `test(productos): pruebas del controlador con MockMvc` |
| 11 | `postman/productos.postman_collection.json`, `docs/capturas/productos-*.png` | Colección de la §7 + capturas | Correr la colección con Docker arriba: todo en verde | `test(postman): colección de pruebas funcionales de productos` |
| 12 | `docs/secciones/04-modelo-datos-y-arquitectura.md` + `docs/diagramas/entidad_relacion.puml` + `.png` | Puntos 1–3 de la §8 (ER, diccionario de datos, normalización) | ≥ 650 palabras; el PNG muestra las 6 tablas y cardinalidades | `docs(modelo-datos): diagrama entidad-relación y diccionario de datos` |
| 13 | El mismo `.md` + `docs/diagramas/arquitectura_capas.puml` + `.png` | Puntos 4–7 de la §8 (arquitectura, SOLID, código limpio, referencias) | Total de la sección ≥ 1300 palabras | `docs(arquitectura): diseño en capas, SOLID y código limpio` |

**Al terminar el commit 13 — abrir el Pull Request:**
```bash
git fetch origin && git merge origin/main     # traer lo último de main (puede venir ya el módulo de insumos)
mvn -q test
git push
```
En GitHub: *Compare & pull request* → base `main` ← `feature/productos`.
Título: `Módulo de productos y recetas`. Descripción: endpoints, pruebas, cómo probar y `Closes #<issue>`.
Correcciones pedidas en la revisión: un commit por cada una, `fix(productos): <qué se corrigió>`.

**Checklist final:** 13 commits propios visibles en GitHub · `mvn test` en verde · Postman en verde · PR abierto · sección y 2 diagramas subidos.

## 10. Prompt sugerido para tu IA

```
IMPORTANTE: trabajaremos COMMIT POR COMMIT siguiendo la tabla "Plan EXACTO de commits" (sección 9).
En cada respuesta dame SOLO el commit que te pida: el contenido COMPLETO de cada archivo de ese commit,
el comando de verificación y los comandos git exactos (git add de esos archivos, git commit -m con el
mensaje EXACTO de la tabla, git push). Sin Co-Authored-By ni menciones a IA. No adelantes commits.
Si la verificación falla, te pego el error y lo corregimos antes de hacer el commit.
Empecemos por el commit 1.

Eres un desarrollador senior Java/Spring Boot. Te adjunto dos archivos: el contexto del equipo
(00-LEEME-PRIMERO-EQUIPO.md) y mi tarea (03-JUAN-JOSE-productos-recetas.md).
El proyecto base ya existe (Spring Boot 3.3.5, Java 21, paquete co.labahia.api) con las entidades,
repositorios y excepciones descritos en el 00: NO los reescribas, úsalos tal cual.
Genera, archivo por archivo y completos, todos los archivos de la sección 2 de mi tarea, siguiendo
exactamente las firmas, reglas y respuestas HTTP indicadas, con código limpio y principios SOLID,
Javadoc breve en español. Luego genera las pruebas JUnit 5 + Mockito + MockMvc de la sección 6 y la
colección Postman v2.1 de la sección 7. Al final, redacta mi sección del documento (sección 8) en
español, en prosa académica, mínimo 1300 palabras, con citas APA 7 reales, y los diagramas
entidad-relación y de arquitectura en PlantUML.
```

## 11. Tu parte del video (≈ 3 min) — ver tabla en el 00 §9

Graba tu clip `video-juan-josé.mp4` **después** de terminar tus commits, con el proyecto corriendo en tu computador.
Guion (dilo con tus palabras):
1. (20 s) "Soy Juan José Puello Valdez y desarrollé el módulo de productos y recetas y el diseño de datos y arquitectura."
2. (60 s) Muestra el diagrama entidad-relación (explica producto–receta–insumo y por qué el detalle de venta guarda el precio) y el diagrama de arquitectura en capas.
3. (40 s) Muestra en el editor `ProductoServiceImpl`: el método `construirReceta` (refactorización *Extract Method*) y el cálculo de `disponibilidad`. Menciona 2 principios SOLID con ejemplos del código.
4. (50 s) Demo: crear un producto con receta → consultar disponibilidad (unidades e insumo limitante) → actualizar la receta → error con receta vacía (400).
5. (10 s) `mvn test` con tus pruebas en verde.

Súbelo a la carpeta compartida del grupo antes del **4 de diciembre 12:00 m** y avisa por el chat.
