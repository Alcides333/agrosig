<#
.SYNOPSIS
    Borra únicamente los usuarios de prueba (email LIKE 'smoketest%') creados
    por scripts/smoke-test.ps1 y todos sus datos relacionados, respetando el
    orden de llaves foráneas. Pide confirmación antes de borrar y soporta -WhatIf.
#>
[CmdletBinding(SupportsShouldProcess = $true, ConfirmImpact = "High")]
param(
    [string]$MySqlPath = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$Database = "agrosig_db",
    [string]$DbUser = "root"
)

$ErrorActionPreference = "Stop"
$raiz = Split-Path -Parent $PSScriptRoot
$envPath = Join-Path $raiz "agrosig-backend\.env"

function Write-Paso($ok, $mensaje) {
    if ($ok) { Write-Host "[PASS] $mensaje" -ForegroundColor Green }
    else { Write-Host "[FAIL] $mensaje" -ForegroundColor Red }
}

if (-not (Test-Path $MySqlPath)) {
    Write-Paso $false "No se encontró mysql.exe en: $MySqlPath (usa -MySqlPath para indicar la ruta correcta)."
    exit 1
}
if (-not (Test-Path $envPath)) {
    Write-Paso $false "No existe $envPath."
    exit 1
}

$dbPassword = $null
Get-Content $envPath | ForEach-Object {
    $linea = $_.Trim()
    if ($linea.StartsWith("DB_PASSWORD=")) {
        $dbPassword = $linea.Substring("DB_PASSWORD=".Length)
    }
}
if (-not $dbPassword) {
    Write-Paso $false "No se encontró DB_PASSWORD en $envPath."
    exit 1
}

# --- Archivo de opciones temporal: nunca pasar la contraseña como argumento de mysql.exe ---
$optionsFile = [System.IO.Path]::GetTempFileName()
try {
    $contenidoOpciones = "[client]`r`npassword=$dbPassword`r`n"
    # -WhatIf:$false fuerza esta escritura aunque el script se invoque con -WhatIf:
    # el archivo de opciones solo sirve para leer (diagnóstico), no para borrar nada.
    Set-Content -Path $optionsFile -Value $contenidoOpciones -Encoding ASCII -NoNewline -WhatIf:$false
    $defaultsArg = "--defaults-extra-file=$optionsFile"

    function Invoke-Sql {
        param([string]$Sql)
        $resultado = & $MySqlPath $defaultsArg -u $DbUser -N -B -e $Sql $Database 2>&1
        if ($LASTEXITCODE -ne 0) {
            throw "Error ejecutando SQL: $resultado"
        }
        return $resultado
    }

    # --- 1. Localizar usuarios smoketest* ---
    $idsUsuarios = Invoke-Sql "SELECT id FROM usuarios WHERE email LIKE 'smoketest%';"
    if (-not $idsUsuarios) {
        Write-Host "No hay usuarios 'smoketest*' para borrar." -ForegroundColor Yellow
        exit 0
    }
    $listaIds = ((@($idsUsuarios) | Where-Object { $_.Trim() -ne "" }) -join ",")

    # --- 2. Diagnóstico: cuántas filas se borrarían en cada tabla ---
    $conteos = [ordered]@{
        "items_venta" = "SELECT COUNT(*) FROM items_venta iv JOIN ventas v ON iv.venta_id = v.id WHERE v.usuario_id IN ($listaIds);"
        "items_compra" = "SELECT COUNT(*) FROM items_compra ic JOIN compras c ON ic.compra_id = c.id WHERE c.usuario_id IN ($listaIds);"
        "compras"     = "SELECT COUNT(*) FROM compras WHERE usuario_id IN ($listaIds);"
        "proveedores" = "SELECT COUNT(*) FROM proveedores WHERE usuario_id IN ($listaIds);"
        "pagos_credito" = "SELECT COUNT(*) FROM pagos_credito pc JOIN creditos c ON pc.credito_id = c.id WHERE c.usuario_id IN ($listaIds);"
        "creditos"    = "SELECT COUNT(*) FROM creditos WHERE usuario_id IN ($listaIds);"
        "ventas"      = "SELECT COUNT(*) FROM ventas WHERE usuario_id IN ($listaIds);"
        "productos"   = "SELECT COUNT(*) FROM productos WHERE usuario_id IN ($listaIds);"
        "categorias"  = "SELECT COUNT(*) FROM categorias WHERE usuario_id IN ($listaIds);"
        "clientes"    = "SELECT COUNT(*) FROM clientes WHERE usuario_id IN ($listaIds);"
        "usuarios"    = "SELECT COUNT(*) FROM usuarios WHERE id IN ($listaIds);"
    }

    Write-Host ""
    Write-Host "Usuarios 'smoketest*' encontrados: $($listaIds.Split(',').Count)" -ForegroundColor Cyan
    foreach ($tabla in $conteos.Keys) {
        $n = (Invoke-Sql $conteos[$tabla]) -join ""
        Write-Host ("  {0,-14} {1} fila(s)" -f $tabla, $n.Trim())
    }
    Write-Host ""

    # --- 3. Confirmación / -WhatIf (no se ejecuta ningún DELETE hasta este punto) ---
    if (-not $PSCmdlet.ShouldProcess("$Database", "Borrar usuarios smoketest* y sus datos relacionados")) {
        exit 0
    }

    # --- 4. Borrado transaccional, en orden seguro de llaves foráneas ---
    $sqlBorrado = @"
START TRANSACTION;
DELETE iv FROM items_venta iv JOIN ventas v ON iv.venta_id = v.id WHERE v.usuario_id IN ($listaIds);
DELETE ic FROM items_compra ic JOIN compras c ON ic.compra_id = c.id WHERE c.usuario_id IN ($listaIds);
DELETE FROM compras WHERE usuario_id IN ($listaIds);
DELETE FROM proveedores WHERE usuario_id IN ($listaIds);
DELETE pc FROM pagos_credito pc JOIN creditos c ON pc.credito_id = c.id WHERE c.usuario_id IN ($listaIds);
DELETE FROM creditos WHERE usuario_id IN ($listaIds);
DELETE FROM ventas WHERE usuario_id IN ($listaIds);
DELETE FROM productos WHERE usuario_id IN ($listaIds);
DELETE FROM categorias WHERE usuario_id IN ($listaIds);
DELETE FROM clientes WHERE usuario_id IN ($listaIds);
DELETE FROM usuarios WHERE id IN ($listaIds);
COMMIT;
"@
    $salida = & $MySqlPath $defaultsArg -u $DbUser $Database -e $sqlBorrado 2>&1
    $ok = ($LASTEXITCODE -eq 0)
    if (-not $ok) {
        Write-Host $salida -ForegroundColor Red
    }
    Write-Paso $ok "Datos de usuarios smoketest* borrados."
    if (-not $ok) { exit 1 }
}
finally {
    Remove-Item -Path $optionsFile -Force -WhatIf:$false -ErrorAction SilentlyContinue
}

exit 0
