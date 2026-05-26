# Backend SonarQube

This backend is a set of separate Maven microservices, so the SonarQube integration is configured per service.

## What was added

- JaCoCo coverage generation in each service `pom.xml`
- A backend scan runner: `run-backend-sonar.ps1`

Each backend service is uploaded to SonarQube as its own project:

- `booknext-backend-admin-server`
- `booknext-backend-api-gateway`
- `booknext-backend-auth_service`
- and so on for the remaining services

## Run it

Start SonarQube first from the repository root:

```powershell
docker compose -f docker-compose.sonar.yml up -d
```

Set your token:

```powershell
$env:SONAR_TOKEN="your-token"
```

Run the backend scan:

```powershell
cd Backend\BookNext-Platform-Backend\microservices-architecture
.\run-backend-sonar.ps1
```

Or pass the token directly:

```powershell
.\run-backend-sonar.ps1 -SonarToken "your-token"
```

## Notes

- The script runs `mvn clean verify` for each microservice before scanning it.
- JaCoCo XML reports are generated automatically during `verify`.
- If a service has failing tests or needs local infrastructure, fix that service first and run the script again.
