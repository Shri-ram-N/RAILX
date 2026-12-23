# RAILX

**A Java-based Railway Reservation System built with a Command-Line Interface.**

RAILX is a backend-focused railway reservation system designed to simulate core railway operations, including train management, scheduling, passenger reservations, seat allocation, payments, cancellations, and booking lifecycle management.

Built using Java 25, JDBC, and MySQL, the project demonstrates object-oriented design, database transaction management, concurrency, asynchronous event handling, and backend engineering principles.

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Environment Configuration](#environment-configuration)
- [Database Setup](#database-setup)
- [Running the Application](#running-the-application)
- [Core Workflows](#core-workflows)
- [Engineering Concepts](#engineering-concepts)
- [Current Limitations](#current-limitations)

---

## Overview

RAILX is designed to demonstrate how a reservation-oriented backend system can be structured using core Java and relational database technologies.

The application provides two primary interfaces:

**Passenger**
- Register and authenticate.
- Search trains and connecting journeys.
- View train routes and schedules.
- Book tickets and manage reservations.
- Make payments.
- Cancel passenger reservations.

**Administrator**
- Manage trains and stations.
- Manage train schedules and routes.
- Configure coaches and berths.
- Configure RAC eligibility.
- Monitor bookings and users.
- Access operational information.

The system uses JDBC for database persistence and explicit transaction management for operations involving multiple related records.

---

## Features

### Passenger Management
- Passenger registration and authentication.
- Secure password hashing using Argon2.
- Forgot-password functionality with email OTP verification.
- Passenger profile management.

### Train Search
- Search trains using source, destination, journey date, and travel class.
- View complete train routes and intermediate stops.
- Search for connecting journeys through intermediate stations.
- Validate minimum transfer duration.
- Sort connecting journeys by total journey duration.

### Reservation Management
- Create bookings with multiple passengers.
- Passenger-level reservation statuses:
  - CONFIRMED
  - RAC
  - WAITLISTED
- Automatic seat allocation.
- RAC allocation management.
- Waitlist queue management.
- Passenger-level cancellation.
- Automatic reservation promotion when allocations become available.

### Payment Management
- Payment processing through a mock payment gateway.
- Payment status tracking.
- Idempotency-key validation.
- Booking payment deadline management.
- Transaction-safe payment updates.

### Booking Lifecycle
- Pending-payment booking creation.
- Automatic expiry of unpaid bookings.
- Release of expired booking allocations.
- Promotion of eligible RAC and waitlisted passengers.
- Booking and payment status management.

### Email Notifications
- Booking creation notifications.
- Payment processing notifications.
- Asynchronous event-driven notification handling.

### Administration
- Train management.
- Station management.
- Train schedule management.
- Coach management.
- Berth management.
- RAC eligibility configuration.
- Booking monitoring.
- User management.

---

## Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java 25 |
| Build Tool | Apache Maven |
| Database | MySQL |
| Database Connectivity | JDBC |
| CLI Interface | JLine |
| Password Hashing | Argon2 |
| Logging | SLF4J + Logback |
| Email | Jakarta Mail / Angus Mail |
| Configuration | dotenv-java |
| Concurrency | Java Executor Framework |
| Version Control | Git |

---

## Architecture

RAILX follows a layered architecture that separates presentation, business logic, database access, and domain models.

```text
                   ┌───────────────────────┐
                   │     CLI Interface     │
                   │                       │
                   │ Menus · Input · Output│
                   └───────────┬───────────┘
                               │
                   ┌───────────▼───────────┐
                   │      Services         │
                   │                       │
                   │ Booking               │
                   │ Payment               │
                   │ Train                 │
                   │ Reservation           │
                   │ Authentication        │
                   │ Cancellation          │
                   └───────────┬───────────┘
                               │
                   ┌───────────▼───────────┐
                   │        DAOs           │
                   │                       │
                   │ JDBC Data Access      │
                   └───────────┬───────────┘
                               │
                   ┌───────────▼───────────┐
                   │        MySQL          │
                   │                       │
                   │ Users · Trains        │
                   │ Bookings · Payments   │
                   │ Seats · Stations      │
                   └───────────────────────┘
```

### Supporting Components

**Application Context**

Responsible for manually constructing and wiring application dependencies.

**Transaction Manager**

Controls JDBC transaction boundaries and ensures related database operations are committed or rolled back together.

**Application Event Publisher**

Publishes application events and dispatches them to registered listeners.

**Event Executor**

Executes registered event listeners asynchronously using Java's Executor framework.

**Booking Expiry Scheduler**

Periodically invokes the booking expiry service to process unpaid bookings.

---

## Project Structure

```text
railx/
│
├── database/
│   └── demo/
│       └── railx.sql
│
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── railx/
│       │           ├── config/
│       │           ├── dao/
│       │           ├── database/
│       │           ├── dto/
│       │           ├── event/
│       │           ├── model/
│       │           ├── presentation/
│       │           │   └── cli/
│       │           ├── scheduler/
│       │           ├── security/
│       │           ├── service/
│       │           └── util/
│       │
│       └── resources/
│           └── logback.xml
│
├── .env.example
├── .gitignore
├── README.md
└── pom.xml
```

---

## Prerequisites

Before running RAILX, ensure the following are installed:

- Java Development Kit (JDK) 25
- Apache Maven
- MySQL 8.0 or later
- Git (optional)

Verify your installations:

```bash
java -version
mvn -version
mysql --version
```

---

## Getting Started

### 1. Clone the Repository

```bash
git clone <repository-url>
cd <repository-directory>
```

Navigate to the directory containing `pom.xml`.

### 2. Configure Environment Variables

Create a local `.env` file using the provided example:

```bash
cp .env.example .env
```

Update the values with your actual database and SMTP credentials.

### 3. Create the Database

Connect to MySQL and execute:

```sql
CREATE DATABASE railx
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;
```

### 4. Import the Database Schema

From the project root:

```bash
mysql -u <mysql-username> -p railx < database/demo/railx.sql
```

This creates the tables, indexes, relationships, and constraints required by the application.

---

## Environment Configuration

RAILX uses environment variables for database and email configuration.

Create a `.env` file in the project root.

```env
# Database Configuration
DB_URL=jdbc:mysql://localhost:3306/railx
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password

# SMTP Configuration
SMTP_HOST=smtp.example.com
SMTP_PORT=465
SMTP_USERNAME=your_smtp_username
SMTP_PASSWORD=your_smtp_password
SMTP_FROM=no-reply@example.com
```

| Variable | Description |
|---|---|
| `DB_URL` | MySQL JDBC connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `SMTP_HOST` | SMTP server hostname |
| `SMTP_PORT` | SMTP server port |
| `SMTP_USERNAME` | SMTP authentication username |
| `SMTP_PASSWORD` | SMTP authentication password |
| `SMTP_FROM` | Sender email address |

---

## Running the Application

Build the project:

```bash
mvn clean compile
```

Run the application:

```bash
mvn exec:java
```

The application starts through:

```text
com.railx.Main
```

---

## Core Workflows

### 1. Booking and Payment

```text
Passenger
    │
    ▼
Search Train
    │
    ▼
Select Train and Enter Passengers
    │
    ▼
Booking Service
    │
    ▼
Create Pending Booking
    │
    ▼
Allocate Seats / RAC / Waitlist
    │
    ▼
Set Payment Deadline
    │
    ▼
Payment Processing
    │
    ▼
Update Payment and Booking Status
    │
    ▼
Commit Transaction
    │
    ▼
Publish Payment Event
    │
    ▼
Asynchronous Notification
```

Bookings are initially created with a pending-payment status. The passenger must complete payment before the configured deadline.

### 2. Reservation Promotion

When a passenger reservation is cancelled or an allocation is released:

1. The system identifies eligible RAC passengers.
2. An eligible RAC passenger can be promoted to CONFIRMED.
3. The system checks for available RAC positions.
4. An eligible WAITLISTED passenger can be promoted to RAC.
5. Allocation and passenger status changes are persisted transactionally.

### 3. Automatic Booking Expiry

A scheduled background task checks for expired pending-payment bookings every 30 seconds.

The expiry service:

1. Identifies expired bookings.
2. Updates booking status.
3. Releases active seat allocations.
4. Processes eligible reservation promotions.
5. Commits the database transaction.

### 4. Connecting Journey Search

When passengers search for a journey without a direct train, RAILX can search for two-leg journeys through intermediate stations.

The algorithm:

1. Retrieves available stations.
2. Uses intermediate stations as transfer candidates.
3. Searches for the first train.
4. Searches for second-leg trains on the first train's arrival date and the following date.
5. Validates train-run combinations.
6. Enforces a minimum transfer duration of 30 minutes.
7. Removes duplicate combinations.
8. Sorts results by total journey duration.

---

## Engineering Concepts

RAILX demonstrates several important backend engineering concepts:

- Object-Oriented Programming and SOLID principles.
- Layered architecture.
- DAO and service-layer patterns.
- Constructor-based dependency injection.
- JDBC connection management.
- Database transactions and rollback handling.
- Relational database design.
- Secure password hashing with Argon2.
- Payment idempotency.
- Java concurrency utilities.
- Executor services and thread pools.
- Asynchronous event-driven processing.
- Scheduled background tasks.
- Strategy pattern, Singleton pattern and Observer pattern.
- DTO-based data transfer.
- Structured application logging.

---

## Current Limitations

- Payment processing uses a mock payment gateway; it is not connected to a real payment provider.
- Connecting journey search currently supports two train legs with one intermediate transfer station.
- Application events are handled in-process and are not backed by a persistent message broker.
- Email delivery requires valid SMTP configuration and network availability.
- RAILX is currently a command-line application and does not provide a web or mobile interface.

---

**RAILX — Built to explore real-world backend engineering through Java.**