# Setup

This guide is for Windows 11.

## Install the tools

### 1. Java 25

```powershell
winget install EclipseAdoptium.Temurin.25.JDK
```

Open a new terminal and check the version:

```powershell
java -version
javac -version
```

Both commands must show version 25.

### 2. Maven

Maven is not available in `winget`, so install it by hand:

1. Download the binary zip archive from the [Maven download page](https://maven.apache.org/download.cgi).
2. Extract it to a permanent folder, for example `C:\Tools\maven`.
3. Add its `bin` folder to the `Path` environment variable.
4. Open a new terminal and run `mvn -version`. The output must also show Java 25.

You can skip this step if you only want to build the project: it includes Maven Wrapper (`mvnw.cmd`), which downloads the right Maven version.

### 3. Docker Desktop

Docker runs PostgreSQL for development and for the integration tests. Start Docker Desktop and check it:

```powershell
docker run --rm hello-world
```

## Configuration

The service reads its settings from environment variables. If a required variable is missing, it stops immediately and names the variable.

| Variable | Required | Example | Purpose |
| --- | --- | --- | --- |
| `DATABASE_URL` | yes | `jdbc:postgresql://localhost:54330/uptime` | JDBC address of the database |
| `DATABASE_USER` | yes | `uptime` | Database user |
| `DATABASE_PASSWORD` | yes | none | Database password |
| `ADMIN_PASSWORD_HASH` | yes | none | Output of the `hash-password` command. The password uses Latin letters, digits, and symbols |
| `HOST` | no | `127.0.0.1` | Address of the web server; use `0.0.0.0` in a container |
| `PORT` | no | `8080` | Port of the web server |
| `BEHIND_PROXY` | no | `false` | Set to `true` only when every request comes through a reverse proxy |
| `COOKIE_SECURE` | no | `true` | Set to `false` only for local work without HTTPS |
| `ALLOW_PRIVATE_TARGETS` | no | `false` | Set to `true` only to check local sites during development |
| `TELEGRAM_BOT_TOKEN` | no | none | Token from [@BotFather](https://t.me/BotFather) |
| `TELEGRAM_CHAT_ID` | no | none | Chat that receives the alerts |

Without the Telegram variables, the service writes alerts to the log.

To receive alerts in Telegram:

1. Open [@BotFather](https://t.me/BotFather), send `/newbot`, and copy the token.
2. Send any message to your new bot.
3. Open `https://api.telegram.org/bot<token>/getUpdates` and copy `chat.id` from the answer.
4. Put both values into `.env`.

Copy `.env.example` to `.env` and fill in the values. Git ignores `.env`, so the secrets stay on your computer.

Docker Compose reads `.env` automatically, but Java does not. Load it into the current terminal before you start the service:

```powershell
Get-Content .env | Where-Object { $_ -match '^\w+=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    Set-Item "env:$name" $value
}
```

## Run the project

```powershell
docker compose up -d --wait db
.\mvnw.cmd verify
java -jar target\uptime-monitor.jar hash-password   # first time only; copy the line to .env and load it again
java -jar target\uptime-monitor.jar
```

Then open <http://localhost:8080>.

## Run everything in Docker

This builds the image and starts the service together with its database:

```powershell
docker compose build
docker compose run --rm --no-deps app hash-password   # first time only; put the line into .env
docker compose up -d --wait
```

Then open <http://localhost:8080>. `docker compose stop` waits for running checks to finish.

## Common problems

| Problem | Likely cause |
| --- | --- |
| `java` is not recognized | The terminal was opened before the installation; open a new one |
| `mvn -version` shows another Java version | `JAVA_HOME` points to an older JDK |
| Port 54330 is already in use | Another program uses it; change the port in `compose.yaml` and `DATABASE_URL` |
| Integration tests cannot find Docker | Docker Desktop is not running |
| The PostgreSQL 18 container does not start | The volume must be mounted at `/var/lib/postgresql`, not at `/var/lib/postgresql/data` as in older versions |
