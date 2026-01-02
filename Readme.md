# 🏗️ Project Chess — Local Development Guide

This repository contains a distributed backend system for analyzing live chess games and sending notifications using a microservice architecture.


## 🧩 Architecture Overview

### Services

- CDS (Core Domain Service) – game, users, tournaments, persistence
- Orchestrator – polling, streaming, scheduling, coordination
- EngineService – chess position evaluation using Stockfish
- Scheduler Service – scheduling & enrichment logic
- Notification Service – in-app + email notifications

### Infrastructure
- PostgreSQL (multiple databases)
- Redis
- RabbitMQ (with management UI)
- Docker + Docker Compose

## ✅ Prerequisites

Make sure you have the following installed:

- Docker Desktop (with Docker Compose)
- Java 21 (only if building locally)
- Git

Verify:

```bash
docker --version
docker-compose --version
```

## 📁 Repository Structure

```psql
Project-Chess/
├── CDS/
├── EngineService/
├── Orchestrator/
├── Schedular-service/
├── Notification Service/
├── docker/
│   └── postgres/
│       └── init/
│           └── 01-create-dbs.sql
├── docker-compose.yml
├── .env
└── README.md
```

## 🔐 Environment Variables

Create a .env file in the project root:

```dotenv
MAIL_USERNAME=optional_email@gmail.com
MAIL_PASSWORD=optional_app_password
```
>⚠️ Email credentials are optional.
>Mail health checks are disabled, and the system works without SMTP.


## 🛠️ Build All Services

Each service is a Spring Boot application packaged as a Docker image.

From each service directory, run:

```bash
./mvnw clean package -DskipTests
docker build -t <service-name> .
```

#### Recommended image names:

- cds-service
- engine-service
- orchestrator-service
- scheduler-service
- notification-service

Tests are skipped because services depend on infra (DB, MQ, Redis).


## 🚀 Start the Full System

From the project root:

```bash
docker-compose up
```
Or in background:

```bash
docker-compose up -d
```

Docker will:

- Start Postgres, Redis, RabbitMQ
- Create required databases (chess, notif)
- Start services in health-based order

## Health endpoints

| Service       | URL                                                                            |
| ------------- | ------------------------------------------------------------------------------ |
| CDS           | [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) |
| Scheduler     | [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health) |
| Orchestrator  | [http://localhost:8082/actuator/health](http://localhost:8082/actuator/health) |
| EngineService | [http://localhost:8083/actuator/health](http://localhost:8083/actuator/health) |
| Notification  | [http://localhost:8084/actuator/health](http://localhost:8084/actuator/health) |


## ♻️ Reset Everything (Clean Slate)

>⚠️ This deletes all local data.

```bash
docker-compose down -v
docker-compose up
```

