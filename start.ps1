$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Join-Path $root "backend"
$frontendDir = Join-Path $root "frontend"
$jarPath = Join-Path $backendDir "target\it-network-backend-1.0.0.jar"

$javaExe = "C:\Program Files\Java\jdk-21\bin\java.exe"
if (-not (Test-Path $javaExe)) {
    $javaExe = "java"
}

if (-not (Test-Path $jarPath)) {
    Write-Host "Compilation du backend..." -ForegroundColor Cyan
    Push-Location $backendDir
    $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
    .\mvnw.cmd package -DskipTests
    Pop-Location
}

Write-Host "Démarrage du back-end Spring Boot (port 8080)..." -ForegroundColor Cyan
$backendProc = Start-Process -FilePath $javaExe -ArgumentList "-jar", $jarPath -WorkingDirectory $backendDir -PassThru

Write-Host "Attente de la disponibilité de l'API..." -ForegroundColor Yellow
$ready = $false
for ($i = 0; $i -lt 45; $i++) {
    Start-Sleep -Seconds 1
    try {
        $h = Invoke-RestMethod -Uri "http://127.0.0.1:8080/actuator/health" -TimeoutSec 2
        if ($h.status -eq "UP") {
            $ready = $true
            break
        }
    } catch {}
}

if (-not $ready) {
    Write-Host "Le back-end n'a pas répondu sur le port 8080." -ForegroundColor Red
    if ($backendProc -and -not $backendProc.HasExited) { Stop-Process -Id $backendProc.Id -Force }
    exit 1
}

Write-Host "Back-end prêt ! Démarrage du front-end Vite (port 5173)..." -ForegroundColor Green
Write-Host "Ouvrez http://localhost:5173 dans votre navigateur (Ctrl+C pour tout arrêter)." -ForegroundColor Green

try {
    Push-Location $frontendDir
    npm run dev
} finally {
    Pop-Location
    if ($backendProc -and -not $backendProc.HasExited) {
        Write-Host "Arrêt du back-end..." -ForegroundColor Yellow
        Stop-Process -Id $backendProc.Id -Force -ErrorAction SilentlyContinue
    }
}
