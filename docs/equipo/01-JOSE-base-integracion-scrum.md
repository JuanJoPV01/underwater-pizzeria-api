# Tarea de **Jose Antonio Quintero Herrera** — Base del proyecto, Scrum e integración

> Lee primero `00-LEEME-PRIMERO-EQUIPO.md`. Tú desbloqueas al equipo: **la base debe estar en `main` el 2 de diciembre en la mañana.**

## 1. Fase 1 — Base del proyecto (rama `main`, antes que nadie)

Repo nuevo: `jquinteroh2-ops/underwater-pizzeria-api` (público). Invitar como colaboradores a Juan Sebastián,
Juan José e Isaac (*Settings → Collaborators*). Proteger `main` para trabajar por Pull Request.

Archivos de la base:
```
pom.xml                     Spring Boot 3.3.5, Java 21: web, data-jpa, validation, actuator,
                            springdoc-openapi 2.6.0, postgresql; test: starter-test, h2; jacoco 0.8.12
                            groupId co.labahia · artifactId pizzeria-labahia-api · finalName pizzeria-labahia-api
Dockerfile                  multi-etapa (maven:3.9-eclipse-temurin-21 → eclipse-temurin:21-jre-alpine), usuario no root, healthcheck
compose.yaml                db (postgres:17-alpine, 5433:5432, volumen pgdata, healthcheck) + api (8080)
.gitignore, .dockerignore, README.md
src/main/resources/application.yml       datasource por variables DB_URL/DB_USER/DB_PASSWORD, ddl-auto update, swagger en /swagger-ui.html
src/test/resources/application.yml       H2 en memoria (modo PostgreSQL), datos-iniciales false
co/labahia/api/PizzeriaLaBahiaApiApplication.java
domain/model/    Insumo, Producto, LineaReceta, Venta, DetalleVenta, MovimientoInventario, UnidadMedida, EstadoVenta, TipoMovimiento
domain/exception/ RecursoNoEncontradoException, RecursoDuplicadoException, ReglaNegocioException, StockInsuficienteException
repository/      InsumoRepository, ProductoRepository, VentaRepository, MovimientoInventarioRepository   (firmas del 00 §5.2)
service/MovimientoStockService.java       (contrato del 00 §5.3)
dto/ErrorResponse.java
config/GlobalExceptionHandler.java        (tabla del 00 §5), OpenApiConfig.java
src/test/.../domain/ModeloDominioTest.java   pruebas de las reglas de las entidades (RN-01, RN-03, RN-05, RN-08)
```
`mvn test` debe pasar y `docker compose up --build` debe arrancar (sin endpoints todavía, solo `/actuator/health`).

## 2. Fase 2 — Gestión Scrum en GitHub (2 dic)

- *Projects* → tablero con columnas **Product Backlog / Sprint Backlog / In progress / Review / Done**.
- Issues = historias de usuario (HU-01 … HU-12) con etiqueta de módulo, estimación (puntos) y responsable asignado.
- *Milestones* = sprints: **Sprint 1** (base + análisis/diseño), **Sprint 2** (módulos + pruebas), **Sprint 3** (integración, Docker, documento).
- Capturas del tablero para el documento.

## 3. Fase 3 — Integración (3–4 dic)

- Revisar y hacer merge de los 3 PR (orden: insumos → productos → ventas). Dejar comentarios de revisión en el PR (cuenta como evidencia colaborativa).
- `config/DatosIniciales.java`: catálogo de ejemplo (≈10 insumos, 4 productos con receta) cuando `app.datos-iniciales=true`.
- Unir las 3 colecciones en `postman/Pizzeria-LaBahia-API.postman_collection.json` y correr el Runner contra Docker.
- README final del repo (descripción, arquitectura, endpoints, cómo ejecutar, integrantes y qué hizo cada uno).

## 4. Fase 4 — Documento final (4 dic)

Mis secciones (≥ 1600 palabras): portada, tabla de contenidos, **descripción de la problemática**, **justificación**,
**objetivo general y específicos**, **descripción del proyecto**, **gestión Scrum** (roles, artefactos, eventos,
backlog, 3 sprints con burndown, capturas del tablero), **resultados y discusión**, **conclusiones** y **bibliografía**
(unir las referencias de todos, APA 7, orden alfabético).
Ensamblar `docs/secciones/*.md` en Word → Times New Roman 12, interlineado 1.5, ≥ 5000 palabras → PDF en `docs/`.
Entregar en Moodle (vence **4 dic 23:59**) con el link del repo.

## 5. Sustentación (5 dic)

Orden sugerido: Jose (problema, Scrum, arquitectura general) → Juan Sebastián (requisitos, casos de uso, insumos)
→ Juan José (ER, arquitectura, productos) → Isaac (ventas, Docker, demo en Postman). Demo en vivo con `docker compose up`.

## 6. Plan EXACTO de commits de Jose (en `main` la base; después por PR)

| # | Archivos | Verificación | Mensaje |
|---|---|---|---|
| 1 | `pom.xml`, `.gitignore`, `PizzeriaLaBahiaApiApplication.java`, `application.yml` (main y test) | `mvn -q compile` | `chore: proyecto base Spring Boot 3.3.5 con Java 21` |
| 2 | `domain/model/*` (enums + 6 entidades) | `mvn -q compile` | `feat(dominio): entidades y reglas del modelo de inventario y ventas` |
| 3 | `domain/exception/*` | `mvn -q compile` | `feat(dominio): excepciones de negocio` |
| 4 | `repository/*` | `mvn -q compile` | `feat(datos): repositorios Spring Data JPA` |
| 5 | `service/MovimientoStockService.java` | `mvn -q compile` | `feat(servicios): contrato de movimientos de stock entre módulos` |
| 6 | `dto/ErrorResponse.java`, `config/GlobalExceptionHandler.java`, `config/OpenApiConfig.java` | `mvn -q compile` | `feat(config): manejo global de errores JSON y OpenAPI` |
| 7 | `src/test/.../domain/ModeloDominioTest.java` | `mvn -q test` | `test(dominio): pruebas de las reglas de las entidades` |
| 8 | `Dockerfile`, `.dockerignore`, `compose.yaml` | `docker compose up --build` → `/actuator/health` UP | `build: despliegue con Docker y PostgreSQL` |
| 9 | `README.md`, `docs/equipo/*.md` (estos 5 archivos) | — | `docs: README inicial y guía de trabajo del equipo` |
| — | *Merge de los PR: insumos → productos → ventas (con comentarios de revisión)* | `mvn -q test` tras cada merge | (commit de merge de GitHub) |
| 10 | Rama `feature/integracion`: `config/DatosIniciales.java` | `docker compose up --build` con datos | `feat(config): catálogo de datos iniciales de la pizzería` |
| 11 | `postman/Pizzeria-LaBahia-API.postman_collection.json` | Runner completo en verde | `test(postman): colección unificada de la API` |
| 12 | `docs/secciones/01-…md`, `02-gestion-scrum.md`, `docs/capturas/scrum-*.png` | ≥ 1200 palabras | `docs(scrum): problemática, objetivos y gestión Scrum` |
| 13 | `docs/secciones/07-conclusiones.md`, `docs/Documento-Final.pdf`, `README.md` final | Word: TNR 12, 1.5, ≥ 5000 palabras | `docs: documento final y README del proyecto` |

## 7. Datos que faltan de los compañeros

| Integrante | Código estudiantil | Usuario GitHub |
|---|---|---|
| Juan Sebastián Díaz González | | |
| Juan José Puello Valdez | | |
| Isaac David Vásquez Ramos | | |

## 8. Video y sustentación

- Grabar mis 2 clips (apertura 3–4 min y cierre 1 min, ver 00 §9).
- Recibir los clips (4 dic 12:00 m), unirlos en orden con títulos por integrante, exportar 1080p y subir a YouTube **no listado**; poner el link en el documento, en el README y en Moodle.
- Falta la **plantilla** que adjuntó el profesor en la plataforma: el documento final se arma sobre ella.
