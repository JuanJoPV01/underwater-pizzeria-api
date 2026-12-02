# Tarea de **Juan Sebastián Díaz González** — Módulo de Insumos e Inventario

> Lee primero `00-LEEME-PRIMERO-EQUIPO.md` (contexto, entidades, convenciones, git).
> Dale a tu IA **los dos archivos** y pégale el *prompt sugerido* del final.

Rama: **`feature/insumos`** · Endpoint base: **`/api/v1/insumos`** · Paquete: `co.labahia.api`

## 1. Qué te toca

1. **Código** del módulo de insumos e inventario (DTOs, mapper, 2 servicios, controlador).
2. **Pruebas JUnit** (unitarias con Mockito + de controlador con MockMvc).
3. **Peticiones Postman** de tu módulo.
4. **Sección del documento:** elicitación, requisitos funcionales y no funcionales, reglas de negocio y **casos de uso** (diagrama + especificación).

## 2. Archivos que debes crear (solo estos)

```
src/main/java/co/labahia/api/
├── dto/InsumoDtos.java
├── mapper/InsumoMapper.java
├── service/InsumoService.java
├── service/InventarioService.java
├── service/impl/InsumoServiceImpl.java
├── service/impl/InventarioServiceImpl.java      ← implementa InventarioService Y MovimientoStockService
└── controller/InsumoController.java
src/test/java/co/labahia/api/
├── service/InsumoServiceImplTest.java
├── service/InventarioServiceImplTest.java
└── controller/InsumoControllerTest.java
postman/insumos.postman_collection.json
docs/secciones/03-requisitos-y-casos-de-uso.md
docs/diagramas/casos_de_uso.png  (+ casos_de_uso.puml o .drawio)
```

## 3. DTOs (`dto/InsumoDtos.java`, clase `final` con records internos)

```java
public record CrearInsumoRequest(
    @NotBlank @Size(max = 80) String nombre,          // "Queso mozzarella"
    @NotBlank @Size(max = 40) String categoria,       // "Lácteos"
    @NotNull UnidadMedida unidad,                     // GRAMO
    @NotNull @PositiveOrZero BigDecimal cantidadInicial,  // 5000
    @NotNull @PositiveOrZero BigDecimal stockMinimo)      // 2000
public record ActualizarInsumoRequest(@NotBlank @Size(max=80) String nombre,
    @NotBlank @Size(max=40) String categoria, @NotNull @PositiveOrZero BigDecimal stockMinimo)
public record EntradaInventarioRequest(@NotNull @Positive BigDecimal cantidad,
    @NotBlank @Size(max=200) String motivo)              // "Compra a proveedor, factura 1520"
public record AjusteInventarioRequest(@NotNull @PositiveOrZero BigDecimal cantidadContada,
    @NotBlank @Size(max=200) String motivo)              // "Conteo físico de cierre"
public record InsumoResponse(Long id, String nombre, String categoria, UnidadMedida unidad,
    BigDecimal cantidadActual, BigDecimal stockMinimo, boolean enAlerta, boolean activo,
    OffsetDateTime actualizadoEn)
public record MovimientoResponse(Long id, String tipo, BigDecimal cantidad, BigDecimal saldo,
    String motivo, Long ventaId, OffsetDateTime fecha)
```
Pon `@Schema(example = "...")` de springdoc en los campos para que Swagger muestre ejemplos.

`mapper/InsumoMapper.java`: clase `final` con métodos estáticos `toResponse(Insumo)` y `toResponse(MovimientoInventario)`.

## 4. Servicios

```java
/** CRUD del catálogo de insumos. Los cambios de stock NO van aquí (SRP). */
public interface InsumoService {
    InsumoResponse crear(CrearInsumoRequest request);
    List<InsumoResponse> listar();                 // solo activos, ordenados por nombre
    InsumoResponse obtener(Long id);
    InsumoResponse actualizar(Long id, ActualizarInsumoRequest request);
    void desactivar(Long id);                      // borrado lógico
}

/** Todo lo que cambia el stock pasa por aquí y deja movimiento en el kardex (RN-07). */
public interface InventarioService {
    InsumoResponse registrarEntrada(Long insumoId, EntradaInventarioRequest request);
    InsumoResponse ajustarPorConteo(Long insumoId, AjusteInventarioRequest request);
    List<MovimientoResponse> kardex(Long insumoId);
    List<InsumoResponse> alertasStockBajo();
}
```

Reglas de implementación:
- `InsumoServiceImpl.crear`: si `existsByNombreIgnoreCase` → `RecursoDuplicadoException` (RN-06). Crea el
  `Insumo`, lo guarda y, si `cantidadInicial > 0`, llama `insumo.ingresar(...)` y guarda un
  `MovimientoInventario` tipo **INICIAL** con motivo "Inventario inicial".
- `actualizar`: valida duplicado con `existsByNombreIgnoreCaseAndIdNot`.
- `obtener` de un id que no existe → `RecursoNoEncontradoException("Insumo", id)`.
- `InventarioServiceImpl implements InventarioService, MovimientoStockService`:
  - `registrarEntrada`: busca con `findByIdParaActualizar` (bloqueo), `insumo.ingresar(cantidad)`, movimiento **ENTRADA** (+cantidad).
  - `ajustarPorConteo`: diferencia = contada − actual; `insumo.ajustarA(contada)`; movimiento **AJUSTE** con la diferencia (si la diferencia es 0, igual se registra con 0 o se omite — documenta la decisión).
  - `kardex`: verifica que el insumo exista y devuelve `findByInsumoIdOrderByFechaDescIdDesc`.
  - `alertasStockBajo`: `insumoRepository.findEnAlerta()`.
  - `aplicarMovimiento(insumo, tipo, cantidad, motivo, ventaId)` (**lo usa Ventas**): si `cantidad > 0` → `insumo.ingresar(cantidad)`; si `< 0` → `insumo.descontar(cantidad.abs())`; luego guarda `new MovimientoInventario(insumo, tipo, cantidad, motivo, ventaId)`.
- Clases `@Service`, métodos de escritura `@Transactional`, de lectura `@Transactional(readOnly = true)`.
- Inyección por constructor. Nombres claros, métodos cortos, sin código repetido (código limpio).

## 5. Controlador (`InsumoController`, `@RestController @RequestMapping("/api/v1/insumos")`, `@Tag` de OpenAPI)

| Método | Ruta | Llama a | Respuesta |
|---|---|---|---|
| POST | `/` | `insumoService.crear` | **201** + header `Location` |
| GET | `/` | `listar` | 200 |
| GET | `/{id}` | `obtener` | 200 / 404 |
| PUT | `/{id}` | `actualizar` | 200 |
| DELETE | `/{id}` | `desactivar` | **204** |
| POST | `/{id}/entradas` | `inventarioService.registrarEntrada` | 200 |
| POST | `/{id}/ajustes` | `inventarioService.ajustarPorConteo` | 200 |
| GET | `/{id}/movimientos` | `kardex` | 200 |
| GET | `/alertas` | `alertasStockBajo` | 200 |

Usa `@Valid @RequestBody` y `@Operation(summary = "...")` en cada método. El controlador depende de las
**interfaces** `InsumoService` e `InventarioService`, no de las implementaciones.

## 6. Pruebas JUnit (mínimo 10)

`InsumoServiceImplTest` (Mockito, `@ExtendWith(MockitoExtension.class)`):
1. crear insumo válido guarda insumo y movimiento INICIAL.
2. crear con nombre repetido lanza `RecursoDuplicadoException`.
3. obtener id inexistente lanza `RecursoNoEncontradoException`.
4. desactivar deja `activo = false`.

`InventarioServiceImplTest`:
5. entrada suma la cantidad y registra movimiento ENTRADA.
6. ajuste fija la cantidad contada y registra la diferencia.
7. `aplicarMovimiento` con cantidad negativa descuenta.
8. `aplicarMovimiento` sin stock suficiente lanza `StockInsuficienteException`.

`InsumoControllerTest` (`@WebMvcTest(InsumoController.class)` + `@MockBean` de los servicios):
9. POST válido → 201.
10. POST con nombre vacío → 400.
11. GET `/{id}` inexistente → 404 (el mock lanza la excepción).

Correr: `mvn test` (todo en verde antes de abrir el PR).

## 7. Postman (`postman/insumos.postman_collection.json`)

Carpeta **"Insumos"** con variable `{{baseUrl}} = http://localhost:8080/api/v1`. Una petición por endpoint
(crear, listar, obtener, actualizar, entrada, ajuste, kardex, alertas, desactivar) + casos de error
(nombre duplicado 409, entrada con cantidad 0 → 400, id inexistente 404). En la pestaña *Tests* de cada
una: `pm.test("status 201", () => pm.response.to.have.status(201));`. Guarda en variable el id creado
(`pm.collectionVariables.set("insumoId", pm.response.json().id)`). Exporta como *Collection v2.1*.
Toma **capturas** de las respuestas (para el documento de Isaac / la sustentación) en `docs/capturas/insumos-*.png`.

## 8. Tu sección del documento (`docs/secciones/03-requisitos-y-casos-de-uso.md`, ≥ 1300 palabras)

1. **Elicitación** — técnicas usadas: entrevista a la dueña, observación del proceso en caja y cocina,
   revisión de las hojas de inventario en papel. Cuenta qué se descubrió (en prosa).
2. **Requisitos funcionales** — tabla `RF-01 … RF-12` (Id, nombre, descripción, prioridad MoSCoW, módulo).
   Cubre los 3 módulos: insumos, productos/recetas, ventas/reportes (ver endpoints en el 00).
3. **Requisitos no funcionales** — `RNF-01 … RNF-08`: rendimiento (respuesta < 500 ms), disponibilidad,
   seguridad (validación de entradas), mantenibilidad (capas, SOLID), portabilidad (Docker),
   usabilidad de la API (JSON, Swagger), integridad (transacciones), pruebas (JUnit).
4. **Reglas de negocio** — tabla RN-01 … RN-09 (copia del 00) explicada.
5. **Diagrama de casos de uso** (Figura) — actores: *Administrador(a)*, *Cajero(a)*, *Cocina* (consulta disponibilidad).
   Casos: Gestionar insumos, Registrar entrada, Ajustar inventario, Consultar kardex, Ver alertas,
   Gestionar productos y recetas, Consultar disponibilidad, Registrar venta, Anular venta, Consultar resumen del día.
   Relaciones `<<include>>` (Registrar venta incluye *Descontar inventario*) y `<<extend>>` (Anular venta extiende Consultar venta).
6. **Especificación de 3 casos de uso** en tabla: *Registrar venta*, *Registrar entrada de mercancía*,
   *Anular venta* (actor, precondiciones, flujo principal, flujos alternos, postcondiciones, reglas).
7. **Historias de usuario** de tu módulo (formato "Como… quiero… para…" + criterios de aceptación) — se las pasas a Jose para el backlog.
8. **Referencias usadas** (APA 7), p. ej.: Sommerville, I. (2016). *Software engineering* (10th ed.). Pearson;
   Pressman, R. S., & Maxim, B. R. (2020). *Software engineering: A practitioner's approach* (9th ed.). McGraw-Hill;
   IEEE. (1998). *IEEE Std 830-1998*.

## 9. Plan EXACTO de commits (12 commits, en este orden)

**Antes de empezar (una sola vez):**
```bash
git config --global user.name  "Juan Sebastián Díaz González"
git config --global user.email "<el correo de TU cuenta de GitHub>"
git clone https://github.com/jquinteroh2-ops/underwater-pizzeria-api.git
cd underwater-pizzeria-api
git checkout -b feature/insumos
mvn -q compile        # la base debe compilar antes de tocar nada
```

**Rutina de CADA commit** (no saltarse la verificación):
```bash
<verificación del commit>          # si falla, se corrige ANTES de hacer commit
git add <solo los archivos del commit>
git commit -m "<mensaje exacto>"
git push -u origin feature/insumos # push después de cada commit: el historial se ve en GitHub
```
Reglas: un commit = solo los archivos indicados · mensajes **exactos** de la tabla · **sin** líneas
`Co-Authored-By` ni menciones a IA · nunca `git push --force` · nunca commitear `target/`.

| # | Archivos (crear o modificar) | Qué contiene | Verificación | Mensaje del commit |
|---|---|---|---|---|
| 1 | `src/main/java/co/labahia/api/dto/InsumoDtos.java` | Los 6 records de la §3 con validaciones y `@Schema` | `mvn -q compile` | `feat(insumos): DTOs de insumos y movimientos de inventario` |
| 2 | `src/main/java/co/labahia/api/mapper/InsumoMapper.java` | `toResponse(Insumo)` y `toResponse(MovimientoInventario)` | `mvn -q compile` | `feat(insumos): mapper de entidades a DTO` |
| 3 | `service/InsumoService.java`, `service/InventarioService.java` | Las 2 interfaces de la §4 con Javadoc | `mvn -q compile` | `feat(insumos): interfaces de catálogo e inventario` |
| 4 | `service/impl/InsumoServiceImpl.java` | crear (con movimiento INICIAL), listar, obtener, actualizar, desactivar | `mvn -q compile` | `feat(insumos): implementación del catálogo de insumos` |
| 5 | `src/test/.../service/InsumoServiceImplTest.java` | Pruebas 1–4 de la §6 | `mvn -q test` | `test(insumos): pruebas unitarias del catálogo` |
| 6 | `service/impl/InventarioServiceImpl.java` | Entradas, ajustes, kardex, alertas y `aplicarMovimiento` (implementa `InventarioService` y `MovimientoStockService`) | `mvn -q compile` | `feat(inventario): entradas, ajustes, kardex y movimientos de stock` |
| 7 | `src/test/.../service/InventarioServiceImplTest.java` | Pruebas 5–8 de la §6 | `mvn -q test` | `test(inventario): pruebas unitarias de movimientos de stock` |
| 8 | `controller/InsumoController.java` | Los 9 endpoints de la §5 | `mvn -q compile` y luego `docker compose up --build` → probar en Swagger | `feat(insumos): controlador REST /api/v1/insumos` |
| 9 | `src/test/.../controller/InsumoControllerTest.java` | Pruebas 9–11 de la §6 | `mvn -q test` (todo en verde) | `test(insumos): pruebas del controlador con MockMvc` |
| 10 | `postman/insumos.postman_collection.json`, `docs/capturas/insumos-*.png` | Colección de la §7 + capturas de respuestas | Correr la colección en Postman con Docker arriba: todo en verde | `test(postman): colección de pruebas funcionales de insumos` |
| 11 | `docs/secciones/03-requisitos-y-casos-de-uso.md` | Puntos 1–4 de la §8 (elicitación, RF, RNF, reglas) | Leerlo completo; ≥ 700 palabras en esta parte | `docs(requisitos): elicitación, requisitos y reglas de negocio` |
| 12 | El mismo `.md` + `docs/diagramas/casos_de_uso.puml` + `docs/diagramas/casos_de_uso.png` | Puntos 5–8 de la §8 (diagrama, 3 especificaciones, historias, referencias) | Total de la sección ≥ 1300 palabras; el PNG se ve bien | `docs(casos-uso): diagrama y especificación de casos de uso` |

**Al terminar el commit 12 — abrir el Pull Request:**
```bash
git fetch origin && git merge origin/main     # traer lo último de main; si hay conflicto, avisar a Jose
mvn -q test                                    # todo en verde otra vez
git push
```
En GitHub: *Compare & pull request* → base `main` ← `feature/insumos`.
Título: `Módulo de insumos e inventario (HU de insumos)`. Descripción: qué endpoints hiciste, cuántas
pruebas, cómo probar (`docker compose up --build` + colección Postman) y `Closes #<número del issue>`.
Si Jose pide cambios en la revisión: un commit más por cada corrección con mensaje `fix(insumos): <qué se corrigió>`.

**Checklist final:** 12 commits propios visibles en GitHub · `mvn test` en verde · Postman en verde · PR abierto · sección y diagrama subidos.

## 10. Prompt sugerido para tu IA

```
IMPORTANTE: trabajaremos COMMIT POR COMMIT siguiendo la tabla "Plan EXACTO de commits" (sección 9).
En cada respuesta dame SOLO el commit que te pida: el contenido COMPLETO de cada archivo de ese commit,
el comando de verificación y los comandos git exactos (git add de esos archivos, git commit -m con el
mensaje EXACTO de la tabla, git push). Sin Co-Authored-By ni menciones a IA. No adelantes commits.
Si la verificación falla, te pego el error y lo corregimos antes de hacer el commit.
Empecemos por el commit 1.

Eres un desarrollador senior Java/Spring Boot. Te adjunto dos archivos: el contexto del equipo
(00-LEEME-PRIMERO-EQUIPO.md) y mi tarea (02-JUAN-SEBASTIAN-insumos-inventario.md).
El proyecto base ya existe (Spring Boot 3.3.5, Java 21, paquete co.labahia.api) con las entidades,
repositorios y excepciones descritos en el 00: NO los reescribas, úsalos tal cual.
Genera, archivo por archivo y completos, todos los archivos de la sección 2 de mi tarea, siguiendo
exactamente las firmas, reglas y respuestas HTTP indicadas, con código limpio y principios SOLID,
comentarios Javadoc breves en español. Luego genera las pruebas JUnit 5 + Mockito + MockMvc de la
sección 6 y la colección Postman v2.1 de la sección 7. Al final, redacta mi sección del documento
(sección 8) en español, en prosa académica, mínimo 1300 palabras, con citas APA 7 reales,
y el diagrama de casos de uso en PlantUML.
```

## 11. Tu parte del video (≈ 3 min) — ver tabla en el 00 §9

Graba tu clip `video-juan-sebastián.mp4` **después** de terminar tus commits, con el proyecto corriendo en tu computador.
Guion (dilo con tus palabras):
1. (20 s) "Soy Juan Sebastián Díaz González y desarrollé el módulo de insumos e inventario y el análisis de requisitos."
2. (60 s) Muestra tu sección del documento: técnicas de elicitación, 2–3 requisitos funcionales y no funcionales, reglas RN-01, RN-04, RN-07, RN-08, y el diagrama de casos de uso.
3. (40 s) Muestra en el editor `InsumoServiceImpl` e `InventarioServiceImpl`: por qué son dos servicios (responsabilidad única) y cómo `aplicarMovimiento` deja todo en el kardex.
4. (50 s) Demo en Swagger o Postman: crear un insumo → registrar una entrada → ver el kardex → ver alertas → intentar entrada con 0 (400) y nombre duplicado (409).
5. (10 s) `mvn test` con tus pruebas en verde.

Súbelo a la carpeta compartida del grupo antes del **4 de diciembre 12:00 m** y avisa por el chat.
