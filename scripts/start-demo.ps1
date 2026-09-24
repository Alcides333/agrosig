<#
.SYNOPSIS
    Arranca el backend de AgroSIG listo para la demo: valida MySQL80,
    carga los secretos de agrosig-backend/.env y lanza el backend.
#>
param(
    [switch]$SkipMySQLCheck,
    [int]$Puerto = 8080
)

$ErrorActionPreference = "Stop"
$raiz = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $raiz "agrosig-backend"
$moduloAppDir = Join-Path $backendDir "modulo-app"
$envPath = Join-Path $backendDir ".env"

function Write-Paso($ok, $mensaje) {
    if ($ok) { Write-Host "[PASS] $mensaje" -ForegroundColor Green }
    else { Write-Host "[FAIL] $mensaje" -ForegroundColor Red }
}

# --- 1. MySQL80 ---
if (-not $SkipMySQLCheck) {
    $mysqlViejo = Get-Service -Name "mysql" -ErrorAction SilentlyContinue
    if ($mysqlViejo -and $mysqlViejo.Status -eq "Running") {
        Write-Host "El servicio 'mysql' está corriendo y compite por el puerto 3306 con 'MySQL80'. Deteniéndolo..." -ForegroundColor Yellow
        Stop-Service -Name "mysql" -Force
        Write-Paso $true "Servicio 'mysql' detenido (se usa MySQL80, no este)."
    }

    $mysql80 = Get-Service -Name "MySQL80" -ErrorAction SilentlyContinue
    if (-not $mysql80) {
        Write-Paso $false "No se encontró el servicio 'MySQL80' en esta máquina."
        exit 1
    }
    if ($mysql80.Status -ne "Running") {
        Start-Service -Name "MySQL80"
        Write-Paso $true "Servicio MySQL80 iniciado."
    } else {
        Write-Paso $true "Servicio MySQL80 ya estaba corriendo."
    }

    $intentos = 0
    $puertoListo = $false
    while ($intentos -lt 15 -and -not $puertoListo) {
        $test = Test-NetConnection -ComputerName "localhost" -Port 3306 -WarningAction SilentlyContinue
        if ($test.TcpTestSucceeded) { $puertoListo = $true } else { Start-Sleep -Seconds 2; $intentos++ }
    }
    Write-Paso $puertoListo "Puerto 3306 responde."
    if (-not $puertoListo) { exit 1 }
} else {
    Write-Host "Verificación de MySQL omitida (-SkipMySQLCheck)." -ForegroundColor Yellow
}

# --- 2. Cargar secretos desde agrosig-backend/.env ---
if (-not (Test-Path $envPath)) {
    Write-Paso $false "No existe $envPath. Copia agrosig-backend/.env.example a agrosig-backend/.env y complétalo."
    exit 1
}
Get-Content $envPath | ForEach-Object {
    $linea = $_.Trim()
    if ($linea -and -not $linea.StartsWith("#") -and $linea.Contains("=")) {
        $clave, $valor = $linea.Split("=", 2)
        [System.Environment]::SetEnvironmentVariable($clave.Trim(), $valor.Trim(), "Process")
    }
}
Write-Paso $true "Variables de entorno cargadas desde agrosig-backend/.env."

# --- 3. Instalar módulos (asegura que modulo-app use el código más reciente) ---
Push-Location $backendDir
& mvn -pl modulo-app -am -q -DskipTests install
$instalarOk = ($LASTEXITCODE -eq 0)
Pop-Location
Write-Paso $instalarOk "Módulos compilados e instalados (mvn -pl modulo-app -am install)."
if (-not $instalarOk) { exit 1 }

# --- 4. Lanzar el backend en una ventana separada ---
Start-Process -FilePath "powershell.exe" -ArgumentList @(
    "-NoExit", "-Command",
    "Set-Location '$moduloAppDir'; mvn spring-boot:run"
)
Write-Host "Backend lanzándose en una ventana nueva de PowerShell..." -ForegroundColor Yellow

# --- 5. Esperar a que el backend responda ---
$listo = $false
$intentos = 0
while ($intentos -lt 30 -and -not $listo) {
    Start-Sleep -Seconds 3
    $intentos++
    try {
        $resp = Invoke-WebRequest -Uri "http://localhost:$Puerto/api/auth/login" -Method Post -Body "{}" -ContentType "application/json" -UseBasicParsing -ErrorAction Stop
        $listo = $true
    } catch {
        if ($_.Exception.Response) { $listo = $true }
    }
}
Write-Paso $listo "Backend responde en http://localhost:$Puerto"

# --- 6. Recordatorio de IP para la app móvil ---
Write-Host ""
Write-Host "Si vas a usar un celular físico, corre scripts/ip-local.ps1 y actualiza agrosig-mobile/.env." -ForegroundColor Cyan
Write-Host "Recuerda reiniciar Expo con 'expo start -c' si cambiaste EXPO_PUBLIC_API_URL." -ForegroundColor Cyan

if ($listo) { exit 0 } else { exit 1 }
