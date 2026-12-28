# Uptime Monitor

A self-hosted service that checks websites on a schedule, records every result, and sends a Telegram message when a site goes down or comes back.

It is written in plain Java, without Spring or any other framework. The goal is to show how the parts a framework usually hides actually work: routing, connection pooling, transactions, scheduling, and concurrency.

> **Status:** version 1 is complete. It is not deployed to a public server yet; see [Deployment](docs/deployment.md).

![Status page with five monitors, one of them down](docs/images/status-page.png)

*The screenshots show sample data.*

## Features

- Checks each site every 30 seconds to 24 hours
- Records the status code, the response time, and the reason for a failure
- Opens an incident after several failed checks in a row, and closes it on recovery
- Sends Telegram alerts that survive a restart or a Telegram outage
- Shows a public status page with 30 days of history, and response times for each site
- Lets a single admin manage monitors in the browser
- Lists the latest failed requests for the admin, with the HTTP status or the reason
- Refuses to check addresses in private networks

## Quick start

You need [Docker](https://docs.docker.com/get-started/get-docker/) with the Compose plugin and Git.

```bash
git clone https://github.com/Aratornv1/uptime-monitor.git
cd uptime-monitor
cp .env.example .env
```

Open `.env` and set `DATABASE_PASSWORD` to any long random text. Then create the admin password:

```bash
docker compose build
docker compose run --rm --no-deps app hash-password
```

Copy the printed line into `.env` in place of the empty `ADMIN_PASSWORD_HASH=` line, and start the service:

```bash
docker compose up -d --wait
```

Open <http://localhost:8080> for the status page and <http://localhost:8080/login> to add your first monitor. `docker compose stop` stops everything.

## How it works

```mermaid
flowchart LR
    Scheduler -->|claims due monitors| DB[(PostgreSQL)]
    Scheduler --> Checker -->|GET| Sites[Your sites]
    Checker --> Recorder -->|one transaction: check, status, incident, alert| DB
    Notifier -->|reads the outbox| DB
    Notifier --> Telegram
    Web[Status page and admin] --> DB
```

Decisions worth a look:

- **The database is the schedule.** `FOR UPDATE SKIP LOCKED` lets two copies run without checking a site twice, and a restart continues where the service stopped.
- **Alerts are saved before they are sent** (transactional outbox), so a crash or a Telegram outage does not lose them.
- **Virtual threads** run the checks in simple blocking code, with a semaphore as the limit.
- **A monitor cannot reach the server's own network**: every address is checked before each request.

![Response time chart and incidents of one monitor](docs/images/details-page.png)

## Tech stack

| Part | Choice |
| --- | --- |
| Language | Java 25 (LTS) |
| Web server | `com.sun.net.httpserver.HttpServer` from the JDK |
| HTTP client | `java.net.http.HttpClient` from the JDK |
| Database | PostgreSQL 18, accessed with JDBC and HikariCP |
| Front end | Server-rendered HTML and plain CSS |
| Tests | JUnit and Testcontainers |
| Build and delivery | Maven, Docker, Caddy, GitHub Actions |

## Documentation

Read the documents in this order:

1. [Requirements](docs/requirements.md): what the service must do, and what it will not do
2. [Architecture](docs/architecture.md): the components, the check lifecycle, and the main design decisions
3. [Database](docs/database.md): tables, indexes, and key queries
4. [HTTP routes](docs/routes.md): every page and form
5. [Setup](docs/setup.md): how to install the tools and configure the service
6. [Roadmap](docs/roadmap.md): stages, tasks, and what each stage teaches
7. [Glossary](docs/glossary.md): technical terms explained in simple English
8. [Git flow](docs/git-flow.md): branches, releases, and hotfixes
9. [Deployment](docs/deployment.md): running the service on a server with HTTPS
