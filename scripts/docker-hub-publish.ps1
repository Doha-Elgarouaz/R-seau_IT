param(
    [Parameter(Mandatory = $true)]
    [string]$DockerHubUser,

    [string]$Tag = "1.0.0",

    [switch]$SkipLogin,

    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
$BackendImage = "$DockerHubUser/itnetwork-backend:$Tag"
$FrontendImage = "$DockerHubUser/itnetwork-frontend:$Tag"

Write-Host "=== Publication Docker Hub — IT-Network ===" -ForegroundColor Cyan
Write-Host "Backend  : $BackendImage"
Write-Host "Frontend : $FrontendImage"

if (-not $SkipLogin) {
    if ($DryRun) {
        Write-Host "[DryRun] docker login -u $DockerHubUser" -ForegroundColor Yellow
    } else {
        docker login -u $DockerHubUser
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
}

$Commands = @(
    @("docker", "build", "-t", $BackendImage, "$RootDir\backend"),
    @("docker", "build", "-t", $FrontendImage, "$RootDir\frontend"),
    @("docker", "push", $BackendImage),
    @("docker", "push", $FrontendImage)
)

foreach ($Cmd in $Commands) {
    $Display = $Cmd -join " "
    if ($DryRun) {
        Write-Host "[DryRun] $Display" -ForegroundColor Yellow
    } else {
        Write-Host ">>> $Display" -ForegroundColor Green
        & $Cmd[0] $Cmd[1..($Cmd.Length - 1)]
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
}

Write-Host ""
Write-Host "Terminé ! Pour récupérer ces images sur une autre machine :" -ForegroundColor Cyan
Write-Host "  docker pull $BackendImage"
Write-Host "  docker pull $FrontendImage"
