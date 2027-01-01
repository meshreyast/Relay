# Relay

Relay is a workflow engine. This README covers running the backend on your own machine.

## You need

- Docker Desktop, running
- JDK 21 or newer
- Python 3.9 or newer, only for the mock world

You don't need to install Maven. The `mvnw` script in `backend/` downloads it.

## 1. Create your settings file

From the repo root, copy the example file:

```text
cp .env.example .env
```

Open `.env` and replace the values of `DB_PASSWORD` and `RELAY_API_TOKEN` with your own. The other values work as they are. Git ignores `.env`, so your secrets stay on your machine.

## 2. Start the database

```text
docker compose up -d
docker compose ps
```

The `db` service should be listed as `Up`.

## 3. Load the settings into your terminal

Docker Compose reads `.env` by itself, but Spring Boot doesn't. Run this from the repo root in every new terminal you use for the backend.

PowerShell:

```powershell
Get-Content .env | Where-Object { $_ -match '^\w+=' } | ForEach-Object { $name, $value = $_ -split '=', 2; Set-Item "env:$name" $value }
```

Bash (macOS, Linux or Git Bash):

```bash
set -a; source <(tr -d '\r' < .env); set +a
```

## 4. Start the backend

In the same terminal:

```text
cd backend
./mvnw spring-boot:run
```

In PowerShell, use `.\mvnw.cmd` instead of `./mvnw`. The app is ready when the log says `Started BackendApplication`. It listens on port 8080.

## 5. Check it

In a second terminal, with your own token:

```text
curl -i http://localhost:8080/relay/hello
curl -i -H "Authorization: Bearer <your token>" http://localhost:8080/relay/hello
```

The first call returns 401 and the second returns 200. In PowerShell, use `curl.exe` instead of `curl`.

## Run the tests

Load the settings (step 3), then run this from `backend/`:

```text
./mvnw test
```

Docker must be running, because the tests start their own temporary PostgreSQL. They don't touch your local database.

## Start the mock world

The mock world stands in for outside services such as email and orders. Keep it running in its own terminal:

```text
cd capstone-pack
python3 scripts/mock_world.py --port 9210
```

On Windows the command may be `python` instead of `python3`.

## If something fails

- **`Could not resolve placeholder`:** the settings aren't loaded in this terminal. Repeat step 3.
- **`Password authentication failed`:** PostgreSQL only uses `DB_PASSWORD` when its volume is first created. To start again with a new password, run `docker compose down -v`. This deletes all local data.
- **`Port is already allocated`:** something else uses port 5432. Change the port in `docker-compose.yml` and in `RELAY_DATASOURCE_URL`.
