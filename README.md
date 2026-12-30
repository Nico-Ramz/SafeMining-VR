# SafeMining-VR

Plataforma integral de capacitación y evaluación en seguridad minera que combina un **sistema web de gestión multi-tenant** con **simulaciones de Realidad Virtual (Unity / Meta Quest 3S)** enfocadas en protocolos de seguridad **LOTO (Lockout/Tagout)**.

> Proyecto Final de Ingeniería en Sistemas de Información (UTN).

---

## Arquitectura del Monorepo

```text
SafeMining-VR/
├── Back-ProyectoFinal/    # API REST en Java 17 + Spring Boot 3.1 + PostgreSQL
└── Front-ProyectoFinal/   # SPA en React 18 + TypeScript + Vite
```

---

## Funcionalidades Principales

- **Gestión Multi-Tenant y RBAC:** administración de empresas, coordinadores, empleados y permisos granulares por rol con autenticación **JWT**.
- **Programas de Capacitación:** creación y asignación de programas con objetivos, simulaciones VR, exámenes teóricos aleatorios, ponderaciones y control de intentos acumulativos.
- **Integración con Simulaciones VR:** sincronización automática de escenarios desde Unity (`SafeMiningVR`) y seguimiento de métricas y resultados de ejecución.
- **Certificados Verificables con QR:** editor de plantillas, firmas digitales, generación de PDF (`OpenPDF`) con código QR (`ZXing`) y página pública de verificación.
- **Auditoría, Reportes y Notificaciones:** trazabilidad histórica con `Hibernate Envers`, dashboards analíticos, exportación CSV/PDF y envío de correos SMTP configurable por plataforma.

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.1, Spring Security (JWT), Spring Data JPA, Hibernate Envers, PostgreSQL, OpenPDF, ZXing, OpenCSV, Swagger/OpenAPI, JUnit 5, JaCoCo |
| **Frontend** | React 18, TypeScript, Vite, TailwindCSS, Material UI, Radix UI, TanStack React Query, React Router, Recharts, Vitest |
| **Infraestructura** | Docker, Docker Compose, GitHub Actions |

---

## Ejecución Local

### 1. Backend (`Back-ProyectoFinal/`)

Configurar las variables de entorno necesarias (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_TOKEN`, `JWT_TIME`, `MAIL_USERNAME`, `MAIL_PASSWORD`) o levantar la base de datos y el servicio con Docker Compose:

```bash
cd Back-ProyectoFinal
docker compose up --build
```

O con Gradle:

```bash
cd Back-ProyectoFinal
./gradlew bootRun
```

### 2. Frontend (`Front-ProyectoFinal/`)

```bash
cd Front-ProyectoFinal
npm install
npm run dev
```
