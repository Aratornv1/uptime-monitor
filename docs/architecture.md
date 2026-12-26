# Architecture

The service is a single Java process connected to one PostgreSQL database. The process does three jobs: it checks sites, sends alerts, and serves web pages.

```mermaid
flowchart LR
    Browser -->|HTTP| Web[Web server]
    Web --> DB[(PostgreSQL)]
    Scheduler -->|claims due monitors| DB
    Scheduler -->|one virtual thread per check| Checker
    Checker -->|GET| Sites[Monitored sites]
    Checker -->|result| Recorder[Result recorder]
    Recorder -->|one transaction| DB
    Notifier -->|reads unsent alerts| DB
    Notifier -->|HTTPS| Telegram
```

## Components

| Component | Responsibility |
| --- | --- |
| **Scheduler** | Wakes up every second, finds monitors that are due, and starts their checks |
| **Checker** | Sends one HTTP request and turns the answer or the error into a `CheckResult` |
| **Result recorder** | Saves the result, updates the monitor, and opens or closes an incident |
| **Notifier** | Sends queued alerts to Telegram and retries the ones that failed |
| **Web server** | Routes requests, checks the admin session, and renders HTML |

## Package structure

```text
src/main/java/com/uptimemonitor/
├── App.java        reads the arguments and starts the right mode
├── Service.java    creates all parts of the service and connects them
├── config/         reads environment variables
├── console/        checks URLs from the command line without a database
├── db/             connection pool, transactions, migration runner
├── monitor/        settings, state, and schedule of monitors
├── check/          scheduler, HTTP checker, check results
├── incident/       status rules, incidents, result recorder
├── alert/          alert outbox, Telegram
├── auth/           password hash, sessions, login limit
├── net/            which addresses may be checked
├── status/         data of the public pages
├── maintenance/    deletes old results
├── runtime/        repeated background jobs
├── text/           formatting shared by pages and alerts
└── web/            HTTP server, router, pages
```

Code is grouped by feature, not by technical layer. Everything about incidents is in one place, so a change usually touches one package.

## Code rules

The code follows the SOLID principles:

- **One responsibility.** A class has one reason to change. Settings, state, and schedule of monitors are three classes, even though they use the same table. If a class needs more than about 150 lines, look for a second responsibility.
- **Open for extension.** New behavior is a new class. For example, the scheduler works with any `DueMonitors`, so the console mode and the database mode share it.
- **Replaceable implementations.** Every implementation keeps the promises of its interface, so tests can replace `Checker` with a simple lambda.
- **Small interfaces.** `Checker`, `DueMonitors`, and `ResultListener` have one method each.
- **Dependencies come from outside.** Classes receive their dependencies through constructors. Only `Service` and its modules (`CheckModule`, `AlertModule`, `WebModule`) create and connect them. This is dependency injection without a framework.
- **Business logic does not see JDBC.** `ResultRecorder` works with `RecordingStore`, `Notifier` with `AlertQueue`, and the admin pages with `MonitorService`. The database versions of these interfaces are separate classes. Read-only page queries use SQL directly, because they have no logic of their own.

## The life of a check

1. The scheduler **claims** monitors whose `next_check_at` has passed. The same query moves `next_check_at` forward, so no other worker can take them.
2. Each claimed monitor gets its own virtual thread.
3. The checker verifies that the address is public, then sends the request. No database connection is held during this time.
4. The recorder opens a transaction and locks the monitor's row.
5. In that transaction, it saves the check, updates the status, opens or closes an incident, and queues an alert if one is needed.
6. The notifier finds the queued alert and sends it.

## Status rules

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> UP: check succeeds
    PENDING --> DOWN: failures reach the threshold
    UP --> DOWN: failures reach the threshold
    DOWN --> UP: check succeeds
```

- A failed check below the threshold only increases the failure counter.
- A successful check resets the counter to zero.
- Moving to `DOWN` opens an incident. Its start is the time of the first failed check in the row. Moving from `DOWN` to `UP` closes it.

These rules belong in a pure function: it receives the current state and a result, then returns the new state. It needs no database and no clock, so it is easy to test.

"Paused" is a separate flag, not a status. While a monitor is paused, its open incident stays open.

## Design decisions

### Virtual threads for checks

A check spends almost all its time waiting for the network. Virtual threads make waiting cheap, so the code can stay simple and blocking.

They do not remove the need for limits. A semaphore allows at most 50 checks at once. The scheduler claims no more monitors than there are free permits, so claimed work never waits in a queue.

### The database is the schedule

The next check time is stored in PostgreSQL, not in memory. After a restart, the service continues from where it stopped. `FOR UPDATE SKIP LOCKED` also allows a second copy of the service to run without checking the same site twice.

**Trade-off:** the scheduler sends a small query every second. With an index, this costs very little.

### Alerts are saved before they are sent

If the service called Telegram directly after saving an incident, a crash between the two steps would lose the alert. Instead, the alert is saved in the same transaction as the incident, and a separate worker sends it. This is the **transactional outbox** pattern.

**Trade-off:** if the service crashes after sending an alert but before marking it as sent, the admin gets it twice. A duplicate alert is better than a missing one.

### No framework and few libraries

The runtime dependencies are the PostgreSQL driver, HikariCP, and a logging adapter that HikariCP needs. Migrations, routing, and HTML rendering are written by hand because learning them is a goal of the project. In a commercial project, Spring Boot and Flyway would be a more practical choice.

## Details that are easy to get wrong

- **A scheduled task can stop silently.** If a task in `ScheduledExecutorService` throws an exception, it never runs again. Catch and log every exception inside the task.
- **The `HttpClient` request timeout does not cover the body.** In Java 25, the timer stops when the headers arrive, so a slow body can block a thread for much longer. The checker needs only the headers. It uses `BodyHandlers.ofInputStream()` and closes the stream without reading it.
- **`HttpServer` matches paths by prefix.** A handler for `/` also receives `/anything`. The router must compare the full path and return 404 itself.
- **Java has no built-in HTML escaping.** Every value inserted into a page must go through one `escape` function.

## Security

| Risk | Protection |
| --- | --- |
| SQL injection | `PreparedStatement` parameters everywhere |
| Cross-site scripting (XSS) | Escape all output; send a strict `Content-Security-Policy` header |
| Request forgery (CSRF) | A secret token in every form, plus `SameSite=Lax` cookies |
| Stolen passwords | PBKDF2 hash with a random salt; limited login attempts |
| Stolen sessions | Random session IDs; `HttpOnly` and `Secure` cookies |
| Requests to private networks (SSRF) | Reject loopback, private, link-local, and other reserved addresses before each check |

**Known limitation:** the address is resolved once for validation and may be resolved again by `HttpClient`. An attacker who controls the DNS record could change it between those steps. Only the admin can add URLs, so version 1 accepts this risk.

## Memory

The service is made for a small server:

- Java runs with the serial garbage collector, compact object headers, and a heap of at most 96 MB (`JDK_JAVA_OPTIONS` in the `Dockerfile`).
- The connection pool keeps one idle connection and opens at most five.
- PostgreSQL uses 64 MB of shared buffers.
- The HTTP clients run on virtual threads. With their default executor they kept about 50 platform threads.
- The image contains a Java runtime with only the needed modules (`jlink`), which makes it about 115 MB instead of 318 MB.

With 200 monitors checked every 30 seconds, the measured peak memory went from 198 MiB to 164 MiB for the application and from 69 MiB to under 50 MiB for the database. These are short runs on a development computer, so treat them as estimates. Most of the rest is the Java virtual machine itself.

The optimizing Java compiler stays on: without it, checking the admin password took ten times longer.

## Shutdown

When the process receives a stop signal, it:

1. stops claiming new checks;
2. waits up to 25 seconds for running checks, because the longest timeout is 20 seconds;
3. stops the notifier and the web server;
4. closes the connection pool.
