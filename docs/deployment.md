# Deployment

The service must run all the time, so serverless platforms are not suitable. Any small Linux server with Docker works: 1 CPU and 1 GB of memory are enough.

## What you need

- A server with a public IP address and Docker with the Compose plugin
- A domain or subdomain whose `A` record points to that address
- Open ports 80 and 443; keep every other port closed except SSH

## First start

```bash
git clone https://github.com/Aratornv1/uptime-monitor.git
cd uptime-monitor
cp .env.example .env
```

Edit `.env`:

- `DATABASE_PASSWORD`: a long random value, for example from `openssl rand -base64 32`
- `DOMAIN`: the domain name, such as `status.example.com`
- `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID`: see [Setup](setup.md)
- Remove the line `COOKIE_SECURE=false`

Then create the admin password, add the printed line to `.env`, and start everything:

```bash
docker compose build
docker compose run --rm --no-deps app hash-password
docker compose -f compose.yaml -f compose.prod.yaml up -d --wait
```

Open `https://<your domain>/healthz`. The answer must be `ok`.

## Update

```bash
git pull
docker compose -f compose.yaml -f compose.prod.yaml up -d --build --wait
```

Migrations run at startup. Running checks finish before the old container stops.

## Backup

```bash
docker compose exec -T db pg_dump -U uptime -d uptime | gzip > uptime-$(date +%F).sql.gz
```

Run it every day, for example with `cron`, and copy the file to another computer.

## Watch the watcher

The service cannot report that its own server is down. Add an external check of `https://<your domain>/healthz`.
