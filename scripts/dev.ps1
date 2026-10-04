<#
.SYNOPSIS
    Un solo comando para desarrollo: arranca el backend (carga agrosig-backend/.env),
    actualiza EXPO_PUBLIC_API_URL en agrosig-mobile/.env con la IP local actual,
    y lanza Expo con caché limpia.
#>
param(
    [switch]$SkipMySQLCheck,
    [int]$Puerto = 8080
)

$ErrorActionPreference = "Stop"
$raiz = Split-Path -Parent $PSScriptRoot
$mobileDir = Join-Path $raiz "agrosig-mobile"
$mobileEnvPath = Join-Path $mobileDir ".env"

function Write-Paso($ok, $mensaje) {
    if ($ok) { Write-Host "[PASS] $mensaje" -ForegroundColor Green }
    else { Write-Host "[FAIL] $mensaje" -ForegroundColor Red }
}

# --- 1. Arrancar el backend (reutiliza start-demo.ps1: carga .env, valida MySQL, espera a que responda) ---
$startDemoArgs = @{ Puerto = $Puerto }
if ($SkipMySQLCheck) { $startDemoArgs["SkipMySQLCheck"] = $true }
& (Join-Path $PSScriptRoot "start-demo.ps1") @startDemoArgs
if ($LASTEXITCODE -ne 0) {
    Write-Paso $false "El backend no arrancó correctamente; revisa el log de la ventana de PowerShell que se abrió."
    exit 1
}

# --- 2. Detectar la IP local y actualizar agrosig-mobile/.env ---
$ip = & (Join-Path $PSScriptRoot "ip-local.ps1") -Raw -Puerto $Puerto
if (-not $ip) {
    Write-Paso $false "No se pudo detectar la IP local."
    exit 1
}
$nuevaLinea = "EXPO_PUBLIC_API_URL=http://${ip}:${Puerto}"

if (Test-Path $mobileEnvPath) {
    $lineas = Get-Content -Path $mobileEnvPath
    $reemplazada = $false
    $lineas = $lineas | ForEach-Object {
        if ($_.Trim().StartsWith("EXPO_PUBLIC_API_URL=")) {
            $reemplazada = $true
            $nuevaLinea
        } else {
            $_
        }
    }
    if (-not $reemplazada) {
        $lineas = @($lineas) + $nuevaLinea
    }
    Set-Content -Path $mobileEnvPath -Value $lineas -Encoding UTF8
} else {
    Set-Content -Path $mobileEnvPath -Value $nuevaLinea -Encoding UTF8
}
Write-Paso $true "agrosig-mobile/.env actualizado: $nuevaLinea"

# --- 3. Lanzar Expo con caché limpia (primer plano) ---
Write-Host ""
Write-Host "Lanzando Expo (npx expo start -c)..." -ForegroundColor Cyan
Push-Location $mobileDir
try {
    npx expo start -c
} finally {
    Pop-Location
}
