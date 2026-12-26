# Glossary

Technical words from this documentation, explained in simple English. Each example is a sentence you could use in a pull request or an interview.

## Monitoring

| Term | Meaning | Example |
| --- | --- | --- |
| **uptime** | The part of time when a service works | "Uptime was 99.9% last month." |
| **downtime** | The time when a service does not work | "The update caused ten minutes of downtime." |
| **outage** | An event when a service stops working | "The outage started at noon." |
| **incident** | A recorded problem with a start and an end | "The incident was resolved in five minutes." |
| **threshold** | A limit that triggers an action when it is reached | "The threshold is two failed checks." |
| **response time** | How long a server takes to answer | "The average response time is 120 ms." |

## Concurrency

| Term | Meaning | Example |
| --- | --- | --- |
| **thread** | A sequence of instructions that runs independently of others | "Each check runs in its own thread." |
| **virtual thread** | A lightweight thread managed by Java, not by the operating system | "Virtual threads make blocking code cheap." |
| **blocking** | Making a thread wait until an operation finishes | "This is a blocking call." |
| **semaphore** | A counter that limits how many tasks run at once | "The semaphore has 50 permits." |
| **race condition** | A bug that depends on which operation happens first | "The row lock prevents a race condition." |
| **to claim** | To take a piece of work so that nobody else takes it | "The worker claims ten monitors at a time." |

## Database

| Term | Meaning | Example |
| --- | --- | --- |
| **transaction** | A group of changes that all succeed or all fail | "Both rows are saved in one transaction." |
| **atomic** | Impossible to complete only partly | "The update is atomic." |
| **to roll back** | To cancel the changes of a transaction | "If an insert fails, we roll back." |
| **migration** | A script that changes the database structure | "The migration adds an index." |
| **connection pool** | A set of open connections that are reused | "The pool has ten connections." |
| **outbox** | A table of messages that are waiting to be sent | "The alert is written to the outbox." |
| **retention** | How long data is kept | "The retention period is 35 days." |

## Web and security

| Term | Meaning | Example |
| --- | --- | --- |
| **route** | A method and a path connected to a piece of code | "This route returns the status page." |
| **handler** | Code that processes a request | "The handler validates the form." |
| **to render** | To produce HTML from data | "The server renders the page." |
| **to escape** | To replace special characters so that they are shown as text | "We escape every name." |
| **hash** | A result that cannot easily be turned back into the original | "Only the password hash is stored." |
| **salt** | Random data added to a password before hashing | "Each password has its own salt." |
| **XSS** | An attack that runs foreign JavaScript on your page | "Escaping prevents XSS." |
| **CSRF** | An attack that sends a request using someone else's session | "The token protects the form from CSRF." |
| **SSRF** | An attack that makes your server send a request to a private address | "The address guard blocks SSRF." |

## Engineering

| Term | Meaning | Example |
| --- | --- | --- |
| **trade-off** | An advantage that you get by accepting a disadvantage | "The trade-off is a possible duplicate alert." |
| **dependency** | Code from others that your project needs | "HikariCP is a runtime dependency." |
| **dependency injection** | Giving an object what it needs instead of letting it create it | "The checker gets its client by dependency injection." |
| **out of scope** | Not part of the current work | "Email alerts are out of scope." |
| **graceful shutdown** | Finishing current work before stopping | "Graceful shutdown takes up to 25 seconds." |
| **to deploy** | To put a new version on a server | "We deployed the fix on Friday." |

## Pairs that are easy to confuse

- **Setup** is a noun: "The setup is simple." **Set up** is a verb: "Set up the database."
- **Login** is a noun: "The login page." **Log in** is a verb: "Log in as the admin."
- **Shutdown** is a noun: "A graceful shutdown." **Shut down** is a verb: "Shut down the server."
- **Fail** is a verb: "The check failed." **Failure** is a noun: "Two failures in a row."
