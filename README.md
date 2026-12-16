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

**Receiptly** es una aplicación web full-stack para el análisis inteligente de boletas y control de gastos personales. Permite subir fotografías de comprobantes de compra para extraer automáticamente el comercio, fecha, moneda, productos individuales, precios y totales mediante **Google Gemini**, organizando toda la información en un dashboard interactivo con estadísticas en tiempo real.

---

## Características principales

- **Escaneo inteligente con IA (Gemini Vision):** Extracción estructurada de datos desde imágenes de boletas (`JPG`, `PNG`, `WEBP`) con validación estricta de archivos, límites de tasa (*Rate Limiting*) y cuota diaria por usuario.
- **Dashboard Bento Grid & Analítica:** Resumen de gasto total, promedio por recibo, consumo semanal/mensual, distribución por categorías e historial detallado de productos.
- **Autenticación y Seguridad:** Registro e inicio de sesión con **JWT**, verificación de cuenta por correo electrónico, recuperación de contraseña, cifrado BCrypt y usuarios de base de datos separados para aplicación y migraciones.
- **Diseño Editorial Monocromático (Light / Dark Mode):** Interfaz minimalista con sistema de color 60-30-10, tipografía *Plus Jakarta Sans / Inter / JetBrains Mono* y transición animada entre temas.
- **Arquitectura Containerizada:** Orquestación completa con Docker Compose (`MySQL 9.1`, `Spring Boot API` y `Angular + Nginx`) con *healthchecks* y persistencia en volúmenes.

---

## Stack Tecnológico

| Capa | Tecnologías |
| :--- | :--- |
| **Frontend** | Angular, TypeScript, SCSS (Design Tokens), RxJS, Nginx |
| **Backend** | Java, Spring Boot, Spring Security (JWT), Spring Data JPA, Flyway |
| **Inteligencia Artificial** | Google Gemini API (Análisis multimodal de comprobantes) |
| **Base de Datos** | MySQL 9.1.0 + Migraciones versionadas con Flyway |
| **Infraestructura** | Docker, Docker Compose, Caddy (Proxy inverso en producción) |

---

## Estructura del Repositorio

```text
receipt-analyzer-main/
├── receipt-analyzer-api/        # Backend REST API (Spring Boot + Flyway + Gemini)
│   ├── src/main/java/           # Módulos: ai, auth, config, notification, product, receipt, user
│   ├── src/main/resources/      # Configuración por perfiles (local, docker, prod) y migraciones SQL
│   └── Dockerfile
├── receipt-analyzer-frontend/   # Aplicación Web SPA (Angular + SCSS Bento UI)
│   ├── src/app/core/            # Guards, interceptores JWT y servicios API / Theme
│   ├── src/app/features/        # Vistas: auth, dashboard, receipts, products, statistics, profile
│   ├── src/styles/              # Sistema de diseño monocromático y tokens
│   └── Dockerfile
├── scripts/mysql/               # Scripts de inicialización de usuarios y permisos en MySQL
├── deploy/                      # Configuración de despliegue (Caddyfile)
├── compose.yaml                 # Entorno local/desarrollo con Docker Compose
├── compose.prod.yaml            # Entorno de producción
├── DATABASE.md                  # Esquema y modelo de datos
├── DOCKER.md                    # Guía detallada de contenedores
└── .env.example                 # Plantilla de variables de entorno

## Vista Previa

| Inicio de Sesión | Dashboard Principal |
| :---: | :---: |
| <img width="1711" height="932" alt="image" src="https://github.com/user-attachments/assets/9153b9bc-0dd1-480a-b212-4b30edc18315" />
 | <img width="1909" height="991" alt="image" src="https://github.com/user-attachments/assets/ee267954-dc0d-426d-94aa-b8574217ca30" />
 |

## Endpoints Principales (API REST)

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Registro de nuevo usuario con verificación por correo |
| `POST` | `/api/auth/login` | Autenticación y emisión de token JWT |
| `POST` | `/api/receipts/analyze` | Escaneo y extracción de datos de boleta con Gemini AI |
| `GET` | `/api/receipts` | Listado e historial de boletas registradas por usuario |
| `GET` | `/api/receipts/statistics` | Métricas acumuladas, promedios y consumo mensual |
| `GET` | `/api/products` | Consulta de productos extraídos por comprobante |
