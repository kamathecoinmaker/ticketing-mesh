# Ticketing Mesh

A real-time ticketing and seat-reservation application built with **React** and **Spring Boot**. The project demonstrates authenticated access, temporary seat holds, ticket purchases, and live seat-status updates.

> **Project status:** This README describes the implementation currently present in the repository. Some infrastructure and lifecycle components are present but may need additional wiring or production hardening; see [Implementation notes](#implementation-notes).

## Contents

- [Overview](#overview)
- [Technology stack](#technology-stack)
- [Architecture](#architecture)
- [Seat reservation flow](#seat-reservation-flow)
- [API reference](#api-reference)
- [Running locally](#running-locally)
- [Running with Docker](#running-with-docker)
- [Configuration](#configuration)
- [Security considerations](#security-considerations)
- [Implementation notes](#implementation-notes)
- [Contributing](#contributing)

## Overview

Ticketing Mesh provides a foundation for a ticket-booking system in which users can authenticate, hold a seat temporarily, and purchase an available seat. The backend exposes REST endpoints and a WebSocket endpoint for real-time seat updates. Redis is used for temporary hold data, while Redisson provides distributed locking around purchase operations.

The frontend is a React application. It includes a login flow and a checkout sidebar with a ten-minute countdown for a held seat.

## Technology stack

### Backend

- Java 17
- Spring Boot 3.2.5
- Maven
- Spring Web and Spring Data JPA
- Spring Security with JWT authentication
- PostgreSQL
- Redis and Redisson
- RabbitMQ
- WebSocket with STOMP and SockJS

### Frontend

- React 18
- Create React App
- npm
- HTTP requests to the backend REST API
- WebSocket/STOMP client integration

## Architecture

The repository is organised into two main applications:

```text
ticketing-mesh/
├── backend/
│   └── src/main/java/
│       └── ...
├── frontend/
│   └── src/
│       ├── components/
│       ├── App.js
│       └── ...
└── README.md
```

The backend's main packages include:

| Package | Responsibility |
| --- | --- |
| `config/` | Security, Redis, RabbitMQ, user-details, and WebSocket configuration |
| `controller/` | Authentication and seat REST endpoints |
| `entity/` | Seat entity and seat-status definitions |
| `listener/` | Seat-hold expiry event handling |
| `repository/` | Spring Data repository for seats |
| `security/` | JWT utilities and authentication filter |
| `service/` | Seat hold and ticket purchase business logic |

The frontend contains the React application and UI components, including login and checkout functionality. Its development proxy is configured for backend paths such as `/login`, `/api`, and `/ws`.

## Seat reservation flow

The seat status model includes:

- `AVAILABLE` — the seat can be reserved.
- `PENDING` — the seat is temporarily held.
- `SOLD` — the seat has been purchased.

The intended flow is:

1. A user signs in through `POST /login` and receives a JWT.
2. The client requests a temporary hold for a seat.
3. The backend marks the seat as `PENDING` and stores a Redis hold key with a ten-minute time-to-live.
4. Seat updates are broadcast over the WebSocket topic.
5. The user confirms the purchase. The backend uses a distributed lock to protect the purchase operation and updates the seat status.
6. When a hold expires, the expiry-handling component is intended to make the seat available again.

The frontend checkout sidebar also displays a ten-minute countdown. The backend remains responsible for validating and enforcing seat availability.

## API reference

The backend exposes the following endpoints:

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/login` | Authenticate and obtain a JWT |
| `POST` | `/api/seats/{id}/hold` | Temporarily hold a seat |
| `POST` | `/api/seats/{id}/purchase` | Purchase an available seat |
| `POST` | `/api/seats/{id}/confirm` | Confirm a pending purchase |
| `GET` | `/api/seats/{id}` | Retrieve a seat by ID |

### Login request

```http
POST /login
Content-Type: application/json
```

```json
{
  "username": "admin",
  "password": "admin"
}
```

A successful response contains a token:

```json
{
  "token": "<jwt-token>"
}
```

For protected endpoints, send the token in the HTTP authorization header:

```http
Authorization: Bearer <jwt-token>
```

### WebSocket updates

- WebSocket endpoint: `/ws`
- STOMP topic: `/topic/seats`

Clients can connect to the WebSocket endpoint and subscribe to the topic to receive seat update messages.

## Running locally

### Prerequisites

Install or provide:

- Java 17
- Maven
- Node.js and npm
- PostgreSQL
- Redis
- RabbitMQ

### 1. Prepare PostgreSQL

Create a database named `ticketing`:

```sql
CREATE DATABASE ticketing;
```

The default development configuration expects PostgreSQL on `localhost:5432`, with database name `ticketing`. Update the backend configuration if your local database uses different credentials.

### 2. Start Redis and RabbitMQ

Start Redis on `localhost:6379` and RabbitMQ on `localhost:5672`. The checked-in development configuration uses the default RabbitMQ guest credentials. Use appropriate credentials for your own environment.

### 3. Start the backend

From the repository root:

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

The Spring Boot application uses port `8080` by default unless configured otherwise.

### 4. Start the frontend

Open another terminal:

```bash
cd frontend
npm install
npm start
```

The Create React App development server normally starts at [http://localhost:3000](http://localhost:3000). The frontend proxy configuration forwards the relevant API and WebSocket paths to the backend.

## Running with Docker

Dockerfiles are included in the backend and frontend directories. Build each image from its respective directory:

### Backend

```bash
cd backend
docker build -t ticketing-mesh-backend .
```

### Frontend

```bash
cd frontend
docker build -t ticketing-mesh-frontend .
```

Example commands to start the containers:

```bash
docker run --name ticketing-backend -p 8080:8080 ticketing-mesh-backend
docker run --name ticketing-frontend -p 3000:3000 ticketing-mesh-frontend
```

The backend also requires reachable PostgreSQL, Redis, and RabbitMQ services. Configure their connection addresses for the Docker network; `localhost` inside a container refers to that container, not the host or another service. A Docker Compose configuration is not currently included.

## Configuration

Backend configuration is maintained in `backend/src/main/resources/application.properties`.

The current development setup references:

| Service | Default address |
| --- | --- |
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |
| RabbitMQ | `localhost:5672` |
| Spring Boot | `localhost:8080` |

Before deploying, move database credentials and JWT signing material out of source-controlled configuration and provide them through environment variables or a secrets manager. Never commit production secrets.

## Security considerations

The repository currently includes development-oriented authentication configuration. In particular, the in-memory development account uses the username `admin` and password `admin`. Do not use these credentials in a deployed environment.

Before production use:

- Replace development credentials with a persistent user-management and password-hashing solution.
- Replace the checked-in JWT signing secret with a strong, private secret supplied securely at runtime.
- Enforce HTTPS and secure WebSocket connections.
- Restrict allowed WebSocket origins.
- Validate that the authenticated user owns a seat hold before allowing confirmation or purchase.
- Add appropriate request validation, rate limiting, logging, and monitoring.
- Review database, Redis, and RabbitMQ access controls and credentials.

## Implementation notes

The following points are important when extending the current codebase:

- The frontend currently initialises a local set of 100 seats. The backend API inspected for this README exposes retrieval by seat ID, but no endpoint for listing the complete seat inventory was identified. The frontend inventory and backend inventory therefore need an integration step before they can be treated as a single source of truth.
- The seat expiry listener exists, but its event subscription/wiring should be verified. Do not assume Redis key expiry automatically invokes the listener until that integration is configured and tested.
- RabbitMQ configuration declares a fanout exchange named `seat.updates`. A complete consumer/queue flow should be verified or implemented if RabbitMQ is expected to process updates.
- Seat ownership is not currently represented in the seat entity in the inspected implementation. Add ownership and authorization checks before using this flow for real ticket sales.
- The frontend countdown is a user-interface aid. The backend's hold expiry and purchase validation must be authoritative.

## Contributing

Contributions are welcome. A practical workflow is:

1. Fork the repository.
2. Create a feature branch.
3. Make a focused change and add or update tests.
4. Run the backend build and frontend checks.
5. Open a pull request describing the change and how it was tested.

## License

No license is currently specified in this repository. Unless a license is added by the project owner, all rights remain with the copyright holder and reuse should not be assumed to be permitted.

## Repository

[https://github.com/kamathecoinmaker/ticketing-mesh](https://github.com/kamathecoinmaker/ticketing-mesh)
