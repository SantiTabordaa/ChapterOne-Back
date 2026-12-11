# Modelo de Base de Datos (DER) — Chapter One Backend

Documentación del esquema lógico/físico de la base de datos MySQL (`chapter_one`) generado por Hibernate/JPA a partir de las 12 entidades en `src/main/java/com/utn/chapterone/entities/`.

- **Modelo conceptual (notación Chen)**: [`TpJava-ChapterOne/DER.png`](https://github.com/SantiTabordaa/TpJava-ChapterOne/blob/main/DER.png) *(omite tablas de infraestructura como `password_reset_tokens` y tablas intermedias N:M).*
- **Vocabulario de dominio**: [`TpJava-ChapterOne/GLOSSARY.md`](https://github.com/SantiTabordaa/TpJava-ChapterOne/blob/main/GLOSSARY.md)
- **Decisiones de arquitectura**: [`ADR-0001 — Membresía de club modelada sobre Solicitud`](https://github.com/SantiTabordaa/TpJava-ChapterOne/blob/main/docs/adr/0001-membresia-modelada-en-solicitud.md)

---

## Diagrama Entidad-Relación (Esquema Lógico/Físico — Crow's Foot)

Incluye las **14 tablas reales** en MySQL (12 entidades `@Entity` + 2 tablas intermedias `@JoinTable`: `libros_autores` y `libros_generos`), con nombres físicos en `snake_case`, claves (`PK`, `FK`, `UK`) y tipos SQL.

```mermaid
erDiagram
    autores {
        int id_autor PK
        varchar(255) nombre "NOT NULL"
        varchar(255) apellido "NOT NULL"
        varchar(255) pseudonimo
        varchar(255) nacionalidad
        date fecha_nacimiento
        date fecha_fallecimiento
        varchar(255) lugar_nacimiento
        varchar(255) lugar_fallecimiento
        varchar(2000) resumen
        varchar(255) url_foto
    }

    sagas {
        int id_saga PK
        varchar(255) nombre
    }

    generos {
        int id_genero PK
        varchar(255) nombre_gen UK "NOT NULL"
    }

    libros {
        int id_libro PK
        varchar(255) titulo UK "NOT NULL"
        varchar(255) sinopsis
        int id_saga FK
        int nro_tomo
        int cant_pag
        varchar(255) url_portada
    }

    libros_autores {
        int id_libro FK "NOT NULL"
        int id_autor FK "NOT NULL"
    }

    libros_generos {
        int id_libro FK "NOT NULL"
        int id_genero FK "NOT NULL"
    }

    usuarios {
        int id_usuario PK
        varchar(255) nombre
        varchar(255) apellido
        varchar(255) email UK "NOT NULL"
        varchar(255) url_foto_perfil
        varchar(20) rol "NOT NULL (user|admin)"
        varchar(255) username UK "NOT NULL"
        varchar(255) password "NOT NULL (BCrypt)"
    }

    lecturas {
        int id_lectura PK
        int id_usuario FK "NOT NULL"
        int id_libro FK "NOT NULL"
        varchar(255) estado "quiero leer|leyendo|leido"
        datetime fecha_ini
        datetime fecha_fin
    }

    resena {
        int id_resena PK
        varchar(255) contenido
        double puntaje
        date fecha_resena
        boolean denunciada "DEFAULT false"
        varchar(255) motivo_denuncia
        int id_lectura FK,UK "NOT NULL"
    }

    club {
        int id_club PK
        varchar(255) nombre_club UK "NOT NULL"
        varchar(200) descrip
        int id_genero FK
        int id_admin FK
        boolean privado "DEFAULT false"
    }

    solicitudes {
        int id_solicitud PK
        varchar(255) estado "Pendiente|Aceptado|Rechazado"
        datetime fecha_solicitud
        datetime fecha_union
        varchar(255) rol "miembro"
        int usuario_solicitante FK "NOT NULL"
        int club_solicitado FK "NOT NULL"
    }

    historial_club {
        int id_historial PK
        int id_club FK
        int id_libro FK
        varchar(255) mes_anio "NOT NULL (YYYY-MM)"
    }

    posteos_club {
        int id_posteo PK
        varchar(500) contenido "NOT NULL"
        datetime fecha_hora_creacion "NOT NULL"
        datetime fecha_modificado
        int id_usuario FK
        int id_club FK
        boolean denunciado "DEFAULT false"
        varchar(500) motivo_denuncia
    }

    password_reset_tokens {
        bigint id PK
        varchar(64) token_hash UK "NOT NULL"
        int id_usuario FK "NOT NULL"
        datetime expires_at "NOT NULL"
        datetime used_at
        datetime created_at "NOT NULL"
    }

    sagas |o--o{ libros : "agrupa (id_saga)"
    libros ||--o{ libros_autores : "tiene"
    autores ||--o{ libros_autores : "escribe"
    libros ||--o{ libros_generos : "pertenece"
    generos ||--o{ libros_generos : "clasifica"

    usuarios ||--o{ lecturas : "registra"
    libros ||--o{ lecturas : "es leído en"
    lecturas ||--o| resena : "tiene (1:0..1)"

    generos |o--o{ club : "temática (id_genero)"
    usuarios |o--o{ club : "administra (id_admin)"
    usuarios ||--o{ solicitudes : "solicita"
    club ||--o{ solicitudes : "recibe"
    club |o--o{ historial_club : "registra"
    libros |o--o{ historial_club : "libro del mes"
    usuarios |o--o{ posteos_club : "publica"
    club |o--o{ posteos_club : "contiene"

    usuarios ||--o{ password_reset_tokens : "solicita recupero"
```

---

## Resumen de tablas y mapeo JPA

| Tabla MySQL | Entidad JPA | Propósito | Notas clave / Cascadas |
| :--- | :--- | :--- | :--- |
| `autores` | `Autor` | Autores del catálogo bibliográfico | Relación N:M con `libros` (`mappedBy = "autores"`). |
| `sagas` | `Saga` | Series o colecciones ordenadas de libros | Un libro puede pertenecer a 0 o 1 saga (`libros.id_saga`, `nro_tomo`). |
| `generos` | `Genero` | Categorías literarias para libros y clubes | `nombre_gen` es `UNIQUE NOT NULL`. |
| `libros` | `Libro` | Catálogo de libros | `titulo` es `UNIQUE NOT NULL`. `valoracion` es `@Transient` (se calcula desde `resena.puntaje`, no existe columna en BD). |
| `libros_autores` | `@JoinTable` en `Libro` | Tabla intermedia N:M entre `libros` y `autores` | FKs `id_libro` e `id_autor`. |
| `libros_generos` | `@JoinTable` en `Libro` | Tabla intermedia N:M entre `libros` y `generos` | FKs `id_libro` e `id_genero`. |
| `usuarios` | `Usuario` | Cuentas de **Lector** (`user`) y **Administrador** (`admin`) | `email` y `username` son `UNIQUE NOT NULL`. `CascadeType.ALL` + `orphanRemoval` hacia `solicitudes`. |
| `lecturas` | `Lectura` | Seguimiento de lectura por usuario y libro | Estados: `quiero leer`, `leyendo`, `leido`. `CascadeType.ALL` + `orphanRemoval` hacia `resena`. |
| `resena` | `Resena` | Opinión y puntaje 1:1 con una **Lectura** | `id_lectura` es `UNIQUE NOT NULL`. Incluye campos de **Denuncia** (`denunciada`, `motivo_denuncia`). |
| `club` | `Club` | Comunidades temáticas de lectura | `nombre_club` es `UNIQUE NOT NULL`. `id_admin` referencia al **Administrador de club**. `CascadeType.ALL` + `orphanRemoval` hacia `posteos_club` y `solicitudes`. |
| `solicitudes` | `Solicitud` | **Solicitudes de ingreso** y membresía activa (ADR-0001) | Estados: `Pendiente`, `Aceptado`, `Rechazado`. En `Aceptado` acredita condición de **Miembro** (`rol = 'miembro'`). |
| `historial_club` | `HistorialClub` | **Historial de club** (libros del mes por período) | `mes_anio` en formato `YYYY-MM`. Al eliminar un club, `ClubService` borra sus historiales explícitamente. |
| `posteos_club` | `PosteoClub` | Publicaciones en el muro de un **Club** | Incluye `fecha_modificado` y campos de **Denuncia** (`denunciado`, `motivo_denuncia`). |
| `password_reset_tokens` | `PasswordResetToken` | Infraestructura de recupero de contraseña | `token_hash` (SHA-256 hex de 64 chars) `UNIQUE NOT NULL`. Excluida del DER conceptual. |

---

## Reglas de negocio vigentes en services vs. restricciones en BD (JPA)

El diagrama de arriba refleja el esquema real tal cual lo genera Hibernate (`spring.jpa.hibernate.ddl-auto=update`). Las siguientes reglas hoy se garantizan en la capa de servicios Java, pero **no tienen restricción equivalente en las anotaciones JPA / esquema MySQL** (para revisar si conviene endurecerlas en el futuro):

1. **Unicidad lógica sin `UNIQUE` en base de datos**:
   - `lecturas`: `LecturaService.crear` hace *upsert* por `(id_usuario, id_libro)`, pero `Lectura` no define `@UniqueConstraint(columnNames = {"id_usuario", "id_libro"})`.
   - `solicitudes`: según ADR-0001 y `SolicitudService`, se reutiliza la fila por par `(usuario_solicitante, club_solicitado)`, pero no existe índice único compuesto en `solicitudes`.
   - `historial_club`: `ClubService.establecerLibroMes` hace *upsert* por `(id_club, mes_anio)` (un **Libro del mes** por club y período), sin `UNIQUE(id_club, mes_anio)` en JPA.
   - `sagas`: `SagaService` valida `nombre` obligatorio y único (*case-insensitive*), pero `Saga.nombre` no tiene `@Column(nullable = false, unique = true)`.
2. **Claves foráneas obligatorias por negocio pero nullables en JPA**:
   - `club.id_genero` y `club.id_admin` son obligatorias al crear/editar un club en `ClubService`, pero sus `@JoinColumn` no declaran `nullable = false`.
   - `historial_club.id_club` y `historial_club.id_libro` son validadas como obligatorias en `HistorialClubService`, pero sus `@JoinColumn` no declaran `nullable = false`.
   - `posteos_club.id_usuario` y `posteos_club.id_club` son obligatorias al publicar en `PosteoClubService`, pero sus `@JoinColumn` no declaran `nullable = false`.
3. **Tablas intermedias N:M con `List` (sin PK compuesta)**:
   - `Libro.autores` y `Libro.generos` están mapeadas como `List<>`, por lo que Hibernate crea `libros_autores` y `libros_generos` sin clave primaria compuesta ni restricción contra pares duplicados a nivel SQL.
4. **Longitudes por defecto (`VARCHAR(255)`) en campos de texto largo**:
   - `libros.sinopsis`, `resena.contenido` y `resena.motivo_denuncia` usan el largo por defecto de Hibernate (`255`), a diferencia de `autores.resumen` (`2000`) o `posteos_club.contenido` (`500`).
5. **Integridad de dominio transversal**:
   - La regla de que el **Libro del mes** debe pertenecer al **Género** del club se valida en `ClubService.validarLibroPerteneceAGenero` (no expresable con una FK simple en SQL).
   - Los valores permitidos de `usuarios.rol`, `lecturas.estado` y `solicitudes.estado` se validan en servicios/seguridad sin `CHECK` constraint ni `@Enumerated`.
