<div align="center">

# receiptly

**Tus compras y boletas, organizadas con IA en segundos.**

[![Java](https://img.shields.io/badge/Java-21-0B0B0B?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-1A1A1A?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-19-0B0B0B?style=for-the-badge&logo=angular&logoColor=white)](https://angular.dev/)
[![MySQL](https://img.shields.io/badge/MySQL-9.1-1A1A1A?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-0B0B0B?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)
[![Gemini AI](https://img.shields.io/badge/Gemini_AI-Vision-1A1A1A?style=for-the-badge&logo=googlegemini&logoColor=white)](https://ai.google.dev/)

</div>

---

## Acerca del proyecto

**Receiptly** es una plataforma web full-stack diseñada para digitalizar, analizar y organizar boletas de compra mediante **Inteligencia Artificial**. A partir de una simple fotografía o archivo de un comprobante, el sistema extrae automáticamente el establecimiento, fecha, moneda, desglose de productos, cantidades, precios unitarios y montos totales, transformando recibos físicos en métricas claras y accionables para el control de gastos personales.

---

## Características Principales

- **Análisis Inteligente de Boletas (Gemini Vision):** Procesamiento multimodal de comprobantes (`JPG`, `PNG`, `WEBP`) con validación de integridad de imagen, control de tasa por minuto (*Rate Limiting*) y gestión de cuota diaria por usuario.
- **Dashboard Bento Grid & Analítica Financiera:** Visualización estructurada del gasto total acumulado, promedio por comprobante, evolución semanal/mensual, distribución por categorías e historial detallado de productos adquiridos.
- **Autenticación y Seguridad de Grado Producción:** Flujo completo con **JWT**, verificación de cuenta por correo electrónico, recuperación y restablecimiento seguro de contraseñas, cifrado **BCrypt** y separación de privilegios en base de datos (usuario de aplicación vs. usuario de migraciones).
- **Diseño Editorial Monocromático (Light / Dark Mode):** Interfaz minimalista construida bajo la regla 60-30-10 (`#0B0B0B`, `#1A1A1A`, `#333333`, `#6B6B6B`, `#D9D9D9`, `#FFFFFF`), tipografía *Plus Jakarta Sans / Inter / JetBrains Mono* y transición animada entre temas.
- **Infraestructura Containerizada:** Despliegue reproducible con **Docker Compose** (`MySQL 9.1`, `Spring Boot API` y `Angular + Nginx`), *healthchecks* automatizados, persistencia de volúmenes y soporte para proxy inverso con HTTPS.

---

## Arquitectura y Stack Tecnológico

| Capa | Tecnologías y Herramientas |
| :--- | :--- |
| **Frontend (SPA)** | Angular, TypeScript, SCSS (Design Tokens), RxJS, Nginx |
| **Backend (REST API)** | Java, Spring Boot, Spring Security (JWT), Spring Data JPA, Flyway |
| **Inteligencia Artificial** | Google Gemini API (Extracción estructurada de comprobantes) |
| **Base de Datos** | MySQL 9.1.0 + Migraciones versionadas con Flyway |
| **Contenedores y Deploy** | Docker, Docker Compose, Caddy (Reverse Proxy / TLS) |

---

## Endpoints Principales (API REST)

| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Registro de usuario y envío de correo de verificación |
| `POST` | `/api/auth/login` | Autenticación de credenciales y emisión de token JWT |
| `POST` | `/api/auth/forgot-password` | Solicitud de recuperación de contraseña por correo |
| `POST` | `/api/receipts/analyze` | Escaneo y extracción automática de datos con Gemini AI |
| `GET` | `/api/receipts` | Consulta paginada del historial de boletas del usuario |
| `GET` | `/api/receipts/{id}` | Detalle completo de un comprobante y sus ítems |
| `GET` | `/api/receipts/statistics` | Estadísticas de gasto acumulado, promedios y tendencias |
| `GET` | `/api/products` | Listado consolidado de productos extraídos por compra |
| `GET` | `/api/health` | Verificación de estado del servicio backend |

---

## Estructura del Repositorio

```text
receipt-analyzer-main/
├── receipt-analyzer-api/          # Backend REST API (Spring Boot + Flyway + Gemini)
│   ├── src/main/java/com/receiptanalyzer/
│   │   ├── ai/                    # Integración con Gemini, validación y cuotas de IA
│   │   ├── auth/                  # Seguridad JWT, registro, login y tokens de correo
│   │   ├── config/                # CORS, Rate Limiting, OpenAPI y configuración Spring
│   │   ├── notification/          # Servicio de envío de correos transaccionales
│   │   ├── product/               # Gestión y consulta de productos extraídos
│   │   ├── receipt/               # Lógica de negocio, historial y estadísticas de boletas
│   │   └── user/                  # Perfil y gestión de usuarios
│   ├── src/main/resources/
│   │   ├── db/migration/          # Scripts SQL versionados con Flyway
│   │   └── templates/email/       # Plantillas HTML para notificaciones por correo
│   └── Dockerfile
├── receipt-analyzer-frontend/     # Aplicación Web SPA (Angular + SCSS Bento UI)
│   ├── src/app/
│   │   ├── core/                  # Guards, interceptores JWT y servicios API / Theme
│   │   ├── features/              # Módulos: auth, dashboard, receipts, products, statistics, profile
│   │   └── shared/                # Componentes reutilizables, directivas y modelos
│   ├── src/styles/                # Tokens de diseño monocromático y estilos globales
│   └── Dockerfile
├── scripts/mysql/                 # Scripts de inicialización de usuarios en MySQL
├── deploy/                        # Configuración de Caddyfile para producción
├── compose.yaml                   # Orquestación local con Docker Compose
├── compose.prod.yaml              # Orquestación para servidor de producción
├── DATABASE.md                    # Documentación del modelo relacional
├── DOCKER.md                      # Guía de administración de contenedores
├── DEPLOYMENT.md                  # Guía de despliegue en producción
└── .env.example                   # Plantilla de variables de entorno
