# Requirements

## Problem

When a personal project stops working, its owner often finds out last. Uptime Monitor checks the project regularly and tells the owner within minutes.

## Users

| User | What they want |
| --- | --- |
| **Visitor** | See whether a service is working now and how reliable it has been |
| **Admin** | Choose what to monitor and get an alert when something breaks |

There is exactly one admin. The service has no public registration.

## Functional requirements

### Monitors

- **FR-1.** The admin can create, edit, pause, resume, and delete a monitor.
- **FR-2.** A monitor has a name, a URL, a check interval, a timeout, and a failure threshold.
- **FR-3.** The service rejects invalid values and explains the problem next to the form field.

| Field | Rule | Default |
| --- | --- | --- |
| Name | 1 to 100 characters | none |
| URL | `http` or `https`, up to 2,048 characters, public address | none |
| Interval | 30 to 86,400 seconds | 60 |
| Timeout | 1 to 20 seconds | 10 |
| Failure threshold | 1 to 10 checks | 2 |

### Checks

- **FR-4.** The service sends a `GET` request to each active monitor at its interval.
- **FR-5.** A check is successful if the site answers with a status code from 200 to 399 before the timeout.
- **FR-6.** Every check is saved with its time, outcome, status code, and response time.
- **FR-7.** The response time is measured from sending the request until the response headers arrive.

The service does not follow redirects. A redirect means that the server is alive, so it counts as success. To check the final page, enter its final URL.

### Incidents and alerts

- **FR-8.** An incident opens when the number of failed checks in a row reaches the failure threshold.
- **FR-9.** An incident closes after the first successful check.
- **FR-10.** The admin receives one Telegram message when an incident opens and one when it closes.
- **FR-11.** If Telegram is unavailable, the service tries again later. An alert must not be lost.

### Failed requests

- The admin sees the latest failed requests with the address, the HTTP status or the reason, and the response time
- The page marks the request with which an outage started
- Every failed check is written to the log, without passwords or query parameters from the address

The service sees only its own requests. It cannot see what other traffic does to a monitored site.

### Status page

- **FR-12.** The public page shows the current status of every monitor and its uptime for the last 30 days.
- **FR-13.** The details page shows response times for the last 24 hours and recent incidents.
- **FR-14.** Public pages show the monitor's name but never its URL.

## Non-functional requirements

- **NFR-1. Reliability.** One slow or broken site must not delay checks of the others.
- **NFR-2. Durability.** A restart must not lose saved results, open incidents, or unsent alerts.
- **NFR-3. Security.** Passwords are stored as hashes. All output is escaped. Forms are protected from CSRF. The service does not send requests to private networks.
- **NFR-4. Capacity.** The service handles 200 monitors with a 60-second interval on one small server.
- **NFR-5. Accessibility.** Every page works with a keyboard and does not use color as the only sign of status.

## Out of scope

These ideas are useful, but they are not part of version 1:

- Multiple users, teams, or roles
- Email, SMS, or Slack alerts
- Checks from several regions
- TCP, ping, or DNS checks
- Searching for text in the response body
- A JSON API
