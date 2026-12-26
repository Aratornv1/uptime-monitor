# HTTP routes

The service returns HTML pages, not JSON. HTML forms support only `GET` and `POST`, so every change uses `POST`.

## Public routes

| Method | Path | Result |
| --- | --- | --- |
| `GET` | `/` | Status page with all monitors |
| `GET` | `/monitors/{id}` | Response times and recent incidents for one monitor |
| `GET` | `/login` | Login form |
| `POST` | `/login` | Creates a session, then redirects to `/admin` |
| `GET` | `/healthz` | `200 ok` if the database answers, otherwise `503` |
| `GET` | `/static/{file}` | CSS and icons |

## Admin routes

These routes require a session. Without one, `GET` redirects to `/login` and `POST` returns `403`.

| Method | Path | Result |
| --- | --- | --- |
| `GET` | `/admin` | List of monitors with their settings |
| `GET` | `/admin/failures` | The latest 100 failed requests, with the HTTP status or the reason |
| `GET` | `/admin/monitors/new` | Empty form |
| `POST` | `/admin/monitors` | Creates a monitor |
| `GET` | `/admin/monitors/{id}/edit` | Form with current values |
| `POST` | `/admin/monitors/{id}` | Updates a monitor |
| `POST` | `/admin/monitors/{id}/pause` | Stops checks |
| `POST` | `/admin/monitors/{id}/resume` | Starts checks again, beginning immediately |
| `GET` | `/admin/monitors/{id}/delete` | Confirmation page |
| `POST` | `/admin/monitors/{id}/delete` | Deletes the monitor and its history |
| `POST` | `/logout` | Ends the session |

## Rules for forms

- **Success:** return `303 See Other` with the address of the next page. Refreshing that page does not submit the form again.
- **Invalid input:** return `422` and show the same form with the entered values and a message next to each wrong field.
- **Wrong password:** return `422` and show the login form again.
- **CSRF:** every form in the admin area includes a hidden `csrf_token` field. A missing or wrong token returns `403`.
- **Size:** a request body larger than 16 KB returns `413`.

## Error responses

| Code | When it is used |
| --- | --- |
| `403` | No permission or a wrong CSRF token |
| `404` | Unknown path or monitor |
| `405` | Known path but wrong method; the `Allow` header lists the correct ones |
| `413` | Request body is too large |
| `422` | Form values are invalid |
| `429` | Too many login attempts |
| `500` | Unexpected error; details go to the log, not to the page |
