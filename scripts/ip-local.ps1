<#
.SYNOPSIS
    Detecta la IP local IPv4 de esta máquina y muestra la línea lista para
    pegar en agrosig-mobile/.env como EXPO_PUBLIC_API_URL.
#>
param(
    [int]$Puerto = 8080,
    [switch]$Raw
)

$candidatas = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object {
        $_.IPAddress -notlike "127.*" -and
        $_.IPAddress -notlike "169.254.*" -and
        $_.PrefixOrigin -ne "WellKnown"
    }

if (-not $candidatas -or $candidatas.Count -eq 0) {
    Write-Host "[FAIL] No se encontró ninguna IP local válida." -ForegroundColor Red
    exit 1
}

# Prioriza el adaptador con ruta por defecto activa (normalmente Wi-Fi/Ethernet en uso)
$rutaDefault = Get-NetRoute -DestinationPrefix "0.0.0.0/0" -ErrorAction SilentlyContinue |
    Sort-Object -Property RouteMetric | Select-Object -First 1

$ipElegida = $null
if ($rutaDefault) {
    $ipElegida = $candidatas | Where-Object { $_.InterfaceIndex -eq $rutaDefault.InterfaceIndex } | Select-Object -First 1
}
if (-not $ipElegida) {
    $ipElegida = $candidatas | Select-Object -First 1
}

$ip = $ipElegida.IPAddress

if ($Raw) {
    Write-Output $ip
    exit 0
}

Write-Host "[PASS] IP local detectada: $ip" -ForegroundColor Green
Write-Host ""
Write-Host "Pega esta línea en agrosig-mobile/.env:"
Write-Host "EXPO_PUBLIC_API_URL=http://${ip}:${Puerto}" -ForegroundColor Yellow
exit 0
