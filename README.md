# JEMPE Admin — Panel Administrativo

> Sistema de gestión y seguimiento para el **Club JEMPE de Patinaje de Velocidad**, Quito, Ecuador.
> Asignatura: Ingeniería Web · UDLA · Semestre VI
> Autor: **Miguel Ángel Peña Rodríguez**

**Despliegue:** https://jempe-admin.onrender.com/login

**Video Defensa:** [Evidencia Proyecto – Examen Progreso 2](https://1drv.ms/v/c/1e4eccac1fc22b01/IQDlIE4fMz3qRpCp72xblOOyAdlnVEi5zxzQ--YLnup4Pd0?e=4pOC2Q)

**Video mejoras del Core: https://youtu.be/2CJbqvMBfrA

---

## 📋 Descripción

Aplicación web **Spring Boot MVC** (server-side con Thymeleaf) que administra el núcleo del club
JEMPE: usuarios por rol, deportistas, entrenadores, padres/tutores, perfiles y mediciones,
sesiones de entrenamiento y un motor de clasificación de arquetipos deportivos.

El acceso está segmentado por **cuatro roles** (ADMIN, ENTRENADOR, PADRE, DEPORTISTA), cada uno
con su propia vista y permisos de mínimo privilegio.

### Funcionalidades principales

| Módulo | Descripción |
|---|---|
| 🔐 Usuarios y roles | Administrador inicial por variables de entorno; alta del resto por **invitación de un solo uso** (el usuario elige su propia contraseña). |
| 👨‍🏫 Entrenadores / 👪 Padres | CRUD con validación de **cédula ecuatoriana (algoritmo Módulo 10)** en el back-end. |
| ⛸️ Deportistas | CRUD con categoría, rama y asignación de entrenador; un atleta menor exige tutor. |
| 📐 Perfil y mediciones | Ficha del deportista con historial de **mediciones biométricas** (talla, peso, masa muscular, % grasa, IMC calculado). |
| 🎯 Motor de arquetipos | Clasifica al deportista en uno de **8 arquetipos** comparándolo (z-scores) con perfiles de referencia de patinadores de élite, por rama y categoría. |
| 🏃 Seguimiento y pruebas físicas | Registro de resultados de pruebas (Cooper, 200 m lanzado, Squat Jump, CMJ) con formulario adaptado a cada prueba. |
| 🩺 Bienestar diario | Autorreporte tipo **Hooper** (1–5 ⭐ en sueño, energía, músculos, ánimo) con **semáforo** de estado. |
| 🗓️ Sesiones y plantillas | Sesiones por **bloques** (calentamiento, principal, vuelta a la calma) y **plantillas reutilizables** privadas del entrenador. |
| ⏱️ Ritmo objetivo | Cálculo del tiempo objetivo por vuelta a partir de la mejor vuelta y el % de esfuerzo de cada bloque. |

### Validación de back-end (dato sensible)

`CedulaValidator` implementa el **algoritmo Módulo 10** del Registro Civil ecuatoriano
(provincia válida, tercer dígito de persona natural y dígito verificador) y se invoca antes de
persistir deportistas, entrenadores y padres/tutores.

---

## 🛠️ Stack tecnológico

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 17 |
| Framework | Spring Boot 3.2.5 |
| Presentación | Spring MVC + Thymeleaf |
| Persistencia | Spring Data JPA + Hibernate |
| Migraciones | Flyway (V1–V14) |
| Seguridad | Spring Security 6 (usuarios y roles en base de datos, RBAC de mínimo privilegio) |
| BD desarrollo / pruebas | H2 en memoria (`MODE=PostgreSQL`) |
| BD producción | PostgreSQL (Neon) |
| Build | Maven |
| Despliegue | Docker en Render |

---

## 🧠 Core: motor de perfiles y mejores prácticas aplicadas

El Core compara a cada deportista con 8 perfiles de referencia y muestra su porcentaje de
afinidad con cada uno. Antes, **una sola clase** (`ArquetipoService`, ~380 líneas) leía los
datos, hacía la matemática, comparaba con el grupo y armaba el resultado. Ahora cada tarea
tiene su clase. El resultado que ve el usuario no cambia.

### Principios SOLID

| Principio | Dónde | Qué se gana |
|---|---|---|
| **S** – Responsabilidad única | `ValoresAtleta` (reúne datos), `CalculadoraAfinidad` (matemática), `ComparadorCohorte` (grupo anónimo) | Cada clase cambia por un solo motivo. La fórmula se puede revisar sin tocar consultas ni pantallas. |
| **O** – Abierto/cerrado | `VariableDerivada` y sus implementaciones | Una variable derivada nueva es una clase nueva; no se modifica el código que ya funciona. |

### Patrones de diseño

| Patrón | Dónde | Cómo funciona |
|---|---|---|
| **Strategy** | `VariableDerivada` → `PorcentajeMasaMuscular`, `IndiceElastico` | Cada fórmula está en su clase y todas se usan igual. Spring entrega la lista completa. |
| **Facade** | `ArquetipoService` | El resto de la aplicación solo llama a esta clase; ella coordina a las demás. |

```mermaid
classDiagram
    PerfilAtletaService --> ArquetipoService
    ArquetipoService --> ValoresAtleta
    ArquetipoService --> CalculadoraAfinidad
    ArquetipoService --> ComparadorCohorte
    ComparadorCohorte --> ValoresAtleta
    ValoresAtleta --> VariableDerivada
    VariableDerivada <|.. PorcentajeMasaMuscular
    VariableDerivada <|.. IndiceElastico
    class ArquetipoService {
        <<Facade>>
    }
    class VariableDerivada {
        <<Strategy>>
    }
```

Las clases nuevas están en `src/main/java/com/jempe/admin/service/arquetipo/`.

### Cómo se comprobó

```bash
./mvnw test
```

101 pruebas automáticas, 0 fallos. Las pruebas no se modificaron durante la reorganización.

---

## 🔒 Seguridad

- Autenticación con **Spring Security**; contraseñas cifradas con **bcrypt**.
- **RBAC** por rol (ADMIN / ENTRENADOR / PADRE / DEPORTISTA) con mínimo privilegio.
- Altas de usuarios por **token de invitación de un solo uso** (vence a los 7 días); el admin
  nunca maneja contraseñas ajenas.
- Credenciales y secretos se inyectan por **variables de entorno**, nunca se versionan
  (ver `.env.example`).

---

## ▶️ Ejecución local

Requisitos: JDK 17 y Maven (incluido el wrapper `mvnw`).

```bash
# Perfil local con datos de demostración
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local,demo"
```

Define la variable `ADMIN_PASSWORD` (no tiene valor por defecto) para crear el administrador
inicial. La app queda disponible en `http://localhost:8080/login`.

---

## ☁️ Despliegue

Contenedor **Docker** desplegado en **Render**, con base de datos **PostgreSQL en Neon**.
La configuración de conexión, el administrador inicial y la URL base se definen por **variables
de entorno** (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_SSLMODE`,
`ADMIN_USER`, `ADMIN_PASSWORD`, `APP_BASE_URL`). Flyway aplica las migraciones al arrancar.

---

## 🗂️ Arquitectura (MVC)

```
Controller  →  Service  →  Repository  →  Entity
                  ↓
             Vistas Thymeleaf
```

Capas: controladores (rutas y formularios), servicios (lógica de negocio: arquetipos, bienestar,
sesiones, validación de cédula), repositorios (Spring Data JPA) y entidades (modelo de dominio).

---

## 👤 Autor

**Miguel Ángel Peña Rodríguez** — UDLA, Ingeniería Web.
