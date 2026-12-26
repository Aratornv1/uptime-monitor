# Roadmap

The project has seven stages and 24 tasks. Each stage ends with something that works and can be shown. Estimates assume that an AI assistant writes and tests the code. They do not include the time for human review, creating accounts, or choosing a server.

| Stage | Result | Estimate |
| --- | --- | --- |
| [0. Foundation](#stage-0-foundation) | The project builds locally and in CI | 15 min |
| [1. First checks](#stage-1-first-checks) | A console program checks several sites at once | 13 min |
| [2. Database](#stage-2-database) | Results and the schedule survive a restart | 22 min |
| [3. Public pages](#stage-3-public-pages) | Visitors can see the status page | 20 min |
| [4. Admin area](#stage-4-admin-area) | Monitors can be managed safely in the browser | 23 min |
| [5. Incidents and alerts](#stage-5-incidents-and-alerts) | Telegram reports downtime and recovery | 16 min |
| [6. Production](#stage-6-production) | The service is online and ready for a portfolio | 32 min |

**Total: 141 minutes, or about 2.4 hours.**

Priorities show what matters most:

- **P0:** the core of the product; other tasks depend on it
- **P1:** required before the service goes online
- **P2:** improves the project but does not block the release

## How to work on a task

1. Move the task to **In Progress** on the board. Work on one task at a time.
2. Create a branch from `dev`, for example `feature/um-05-http-checker`.
3. Write the code and its tests.
4. Open a pull request into `dev` with no more than 1,000 changed lines.
5. Merge it when CI passes and every acceptance criterion is met, then move the task to **Done**.

At the end of a stage, release the work: `dev` → `stage` → `main`. The full rules are in [Git flow](git-flow.md).

## Stage 0: Foundation

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-01 | Install the tools and create the Maven project | P0 | 5 min |
| UM-02 | Set up the repository and CI | P0 | 5 min |
| UM-03 | Run PostgreSQL in Docker and load the configuration | P0 | 5 min |

**You will learn:** the Maven lifecycle, project structure, environment-based configuration.

**Done when:** a pull request runs the tests automatically, and the program stops with a clear message if a setting is missing.

## Stage 1: First checks

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-04 | Model monitors and check results | P0 | 3 min |
| UM-05 | Write the HTTP checker | P0 | 5 min |
| UM-06 | Run checks on a schedule with virtual threads | P0 | 5 min |

**You will learn:** records, enums, exceptions, `HttpClient`, executors, semaphores.

**Done when:** the console shows results for several sites, and a very slow site does not delay the others.

## Stage 2: Database

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-07 | Write the migration runner | P0 | 5 min |
| UM-08 | Write the monitor and check repositories | P0 | 6 min |
| UM-09 | Add integration tests with a real database | P0 | 5 min |
| UM-10 | Move the schedule to the database | P0 | 6 min |

**You will learn:** JDBC, connection pools, transactions, row locks, indexes.

**Done when:** the service continues its schedule after a restart, and two running copies never claim the same check.

## Stage 3: Public pages

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-11 | Build the web server and the router | P0 | 7 min |
| UM-12 | Create the status page | P0 | 7 min |
| UM-13 | Create the monitor details page | P2 | 6 min |

**You will learn:** how HTTP works below a framework, HTML escaping, responsive CSS, SVG charts, aggregate queries.

**Done when:** the pages work on a phone and with a keyboard, and a name such as `<script>` appears as plain text.

## Stage 4: Admin area

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-14 | Add login and sessions | P1 | 7 min |
| UM-15 | Add forms to create and edit monitors | P1 | 7 min |
| UM-16 | Add pause, resume, and delete | P2 | 4 min |
| UM-17 | Block requests to private networks | P1 | 5 min |

**You will learn:** password hashing, cookies, CSRF, input validation, SSRF.

**Done when:** every admin route is protected, and `http://169.254.169.254` cannot be monitored.

## Stage 5: Incidents and alerts

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-18 | Write the status rules | P0 | 3 min |
| UM-19 | Record results and incidents in one transaction | P0 | 6 min |
| UM-20 | Send Telegram alerts through an outbox | P1 | 7 min |

**You will learn:** state machines, atomic changes, the outbox pattern, retries with a growing delay.

**Done when:** stopping a test site produces one alert, starting it again produces another, and an alert created while Telegram is unavailable arrives later.

## Stage 6: Production

| ID | Task | Priority | Estimate |
| --- | --- | --- | --- |
| UM-21 | Add cleanup, a health check, and graceful shutdown | P1 | 5 min |
| UM-22 | Package the service with Docker | P1 | 6 min |
| UM-23 | Deploy the service with HTTPS | P1 | 15 min |
| UM-24 | Prepare the project for the portfolio | P2 | 6 min |

**You will learn:** container images, signals, reverse proxies, operating a real service.

**Done when:** the public link works over HTTPS and the service monitors your other projects.

The service must run all the time, so serverless platforms such as Vercel are not suitable. It also cannot report the failure of its own server. For that, use an external check of `/healthz`.

## Ideas for version 2

- Alerts by email or webhook
- Warnings about expiring TLS certificates
- A JSON API with a React dashboard
- A Spring Boot version, to compare both approaches
