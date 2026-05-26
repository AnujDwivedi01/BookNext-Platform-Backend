param(
    [string]$SonarHostUrl = "http://localhost:9000",
    [string]$ProjectPrefix = "booknext-backend",
    [string]$SonarToken
)

$ErrorActionPreference = "Stop"

$resolvedSonarToken = $SonarToken
if ([string]::IsNullOrWhiteSpace($resolvedSonarToken)) {
    $resolvedSonarToken = $env:SONAR_TOKEN
}

if ([string]::IsNullOrWhiteSpace($resolvedSonarToken)) {
    throw "No SonarQube token was provided. Pass -SonarToken 'your-token' or set SONAR_TOKEN first."
}

$serviceDirectories = Get-ChildItem -Directory | Where-Object {
    Test-Path (Join-Path $_.FullName "pom.xml")
} | Sort-Object Name

if (-not $serviceDirectories) {
    throw "No backend services with pom.xml were found."
}

foreach ($serviceDirectory in $serviceDirectories) {
    $serviceName = $serviceDirectory.Name
    $pomPath = Join-Path $serviceDirectory.FullName "pom.xml"
    $projectKey = "$ProjectPrefix-$serviceName"
    $projectName = "BookNext Backend - $serviceName"

    Write-Host ""
    Write-Host "Building $serviceName..."
    & mvn -f $pomPath clean verify
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed for $serviceName."
    }

    Write-Host "Scanning $serviceName in SonarQube..."
    & mvn -f $pomPath org.sonarsource.scanner.maven:sonar-maven-plugin:3.11.0.3922:sonar "-Dsonar.host.url=$SonarHostUrl" "-Dsonar.token=$resolvedSonarToken" "-Dsonar.projectKey=$projectKey" "-Dsonar.projectName=$projectName"
    if ($LASTEXITCODE -ne 0) {
        throw "SonarQube scan failed for $serviceName."
    }
}

Write-Host ""
Write-Host "Backend SonarQube scan completed for all services."
