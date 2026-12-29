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


[https://github.com/kamathecoinmaker/ticketing-mesh](https://github.com/kamathecoinmaker/ticketing-mesh)
