# Uptime Monitor

A self-hosted service that checks websites on a schedule, records every result, and sends a Telegram message when a site goes down or comes back.

It is written in plain Java, without Spring or any other framework. The goal is to show how the parts a framework usually hides actually work: routing, connection pooling, transactions, scheduling, and concurrency.

> **Status:** in development. The build and the project structure are ready. Progress is tracked in the [roadmap](docs/roadmap.md).

## Planned features

- Check each site every 30 seconds to 24 hours
- Record the status code, the response time, and the reason for a failure
- Open an incident after several failed checks in a row, and close it on recovery
- Send Telegram alerts that survive a restart or a Telegram outage
- Show a public status page with 30 days of history
- Manage monitors from a password-protected admin area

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
