<#
.SYNOPSIS
    Crea un usuario de prueba con volumen alto de datos para medir el rendimiento
    del dashboard (GET /api/dashboard/resumen) y revisar sus consultas con EXPLAIN.

.DESCRIPTION
    1. Registra por la API un usuario nuevo smoketestVolumen_<sufijo>@agrosig.test
       (contraseña con BCrypt real, igual que un usuario normal).
    2. Inserta por SQL, solo para ese usuario y solo con INSERT/UPDATE de sus filas:
       100 productos, 30 clientes, 5 proveedores, 5.000 ventas con 15.000 ítems
       repartidas en los últimos 12 meses (algunas hoy, 4% anuladas, 5% con ítems sin
       costo histórico), 200 compras con 400 ítems y 300 fiados con abonos
       (pendientes, parciales, pagados, vencidos y por vencer).
    3. Con -Medir: 1 petición de calentamiento + N medidas del resumen (promedio, mínimo y máximo).

    El stock de los productos NO se cuadra con compras menos ventas: son datos para medir
    tiempos, no para revisar cifras. Se borran con scripts/limpiar-smoke.ps1 (prefijo smoketest).
#>
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$MySqlPath = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$Database = "agrosig_db",
    [string]$DbUser = "root",
    [switch]$Medir,
    [int]$Mediciones = 20
)

$ErrorActionPreference = "Stop"
$raiz = Split-Path -Parent $PSScriptRoot
$envPath = Join-Path $raiz "agrosig-backend\.env"

function Write-Paso($ok, $mensaje) {
    if ($ok) { Write-Host "[PASS] $mensaje" -ForegroundColor Green }
    else { Write-Host "[FAIL] $mensaje" -ForegroundColor Red }
}

if (-not (Test-Path $MySqlPath)) { Write-Paso $false "No se encontró mysql.exe en: $MySqlPath"; exit 1 }
if (-not (Test-Path $envPath)) { Write-Paso $false "No existe $envPath."; exit 1 }

$dbPassword = $null
Get-Content $envPath | ForEach-Object {
    $linea = $_.Trim()
    if ($linea.StartsWith("DB_PASSWORD=")) { $dbPassword = $linea.Substring("DB_PASSWORD=".Length) }
}
if (-not $dbPassword) { Write-Paso $false "No se encontró DB_PASSWORD en $envPath."; exit 1 }

# --- 1. Registrar el usuario por la API ---
$sufijo = Get-Date -Format "yyyyMMddHHmmss"
$email = "smoketestVolumen_$sufijo@agrosig.test"
$clave = "Clave123456"
$body = @{ nombre = "Smoke Volumen"; email = $email; contrasena = $clave } | ConvertTo-Json
$resp = Invoke-RestMethod -Uri "$BaseUrl/api/auth/registro" -Method Post -Body $body -ContentType "application/json"
$token = $resp.datos.token
Write-Paso ([bool]$token) "Usuario $email registrado."

# --- 2. Insertar el volumen por SQL (archivo de opciones temporal: la contraseña nunca va como argumento) ---
$optionsFile = [System.IO.Path]::GetTempFileName()
try {
    Set-Content -Path $optionsFile -Value "[client]`r`npassword=$dbPassword`r`n" -Encoding ASCII -NoNewline
    $defaultsArg = "--defaults-extra-file=$optionsFile"

    $usuarioId = (& $MySqlPath $defaultsArg -u $DbUser -N -B -e "SELECT id FROM usuarios WHERE email = '$email';" $Database) -join ""
    if (-not $usuarioId) { Write-Paso $false "No se encontró el usuario recién registrado en la base."; exit 1 }

    # Solo ASCII: PowerShell 5.1 envía la tubería a mysql.exe en ASCII
    $sql = @"
SET SESSION cte_max_recursion_depth = 20000;
SET @uid = $usuarioId;
START TRANSACTION;

INSERT INTO productos (activo, descripcion, nombre, precio_compra, precio_venta, stock_actual, stock_minimo, unidad_medida, usuario_id)
WITH RECURSIVE n AS (SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 100)
SELECT 1, NULL, CONCAT('Volumen producto ', i), 10000 + i * 500, 14000 + i * 700,
       CASE WHEN i % 10 = 0 THEN 0 WHEN i % 10 = 1 THEN 3 ELSE 50 + i END, 5, 'bulto', @uid FROM n;

INSERT INTO clientes (usuario_id, nombre, telefono, activo)
WITH RECURSIVE n AS (SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 30)
SELECT @uid, CONCAT('Cliente volumen ', i), CONCAT('300000', LPAD(i, 4, '0')), 1 FROM n;

INSERT INTO proveedores (usuario_id, nombre, telefono, productos_que_suministra, activo, fecha_creacion)
WITH RECURSIVE n AS (SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 5)
SELECT @uid, CONCAT('Proveedor volumen ', i), NULL, NULL, 1, NOW(6) - INTERVAL 400 DAY FROM n;

CREATE TEMPORARY TABLE tmp_prod AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id, nombre, precio_compra, precio_venta FROM productos WHERE usuario_id = @uid;
CREATE TEMPORARY TABLE tmp_cli AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id, nombre FROM clientes WHERE usuario_id = @uid;
CREATE TEMPORARY TABLE tmp_prov AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id FROM proveedores WHERE usuario_id = @uid;

-- 5.000 ventas en los ultimos 365 dias (las de i % 365 = 0 caen hoy); 4% anuladas; ~6% a credito
INSERT INTO ventas (fecha_venta, nombre_cliente, tipo_pago, total_venta, usuario_id, cliente_id, estado)
WITH RECURSIVE n AS (SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 5000)
SELECT CASE WHEN i % 365 = 0 THEN CURDATE() + INTERVAL (6 * 60 + (i % 300)) MINUTE
            ELSE CURDATE() - INTERVAL (i % 365) DAY + INTERVAL (6 * 60 + (i * 37) % 720) MINUTE END,
       NULL, CASE WHEN i % 16 = 1 AND i % 25 <> 0 THEN 'CREDITO' ELSE 'CONTADO' END, 0, @uid, NULL,
       CASE WHEN i % 25 = 0 THEN 'ANULADA' ELSE 'ACTIVA' END
FROM n ORDER BY i;

CREATE TEMPORARY TABLE tmp_venta AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id, tipo_pago FROM ventas WHERE usuario_id = @uid;

-- 3 items por venta = 15.000; 5% de las ventas sin costo historico (precio_compra NULL)
INSERT INTO items_venta (cantidad, nombre_producto, precio_unitario, producto_id, subtotal, venta_id, precio_compra)
WITH RECURSIVE k AS (SELECT 1 AS j UNION ALL SELECT j + 1 FROM k WHERE j < 3)
SELECT 1 + ((v.seq + k.j) % 4), p.nombre, p.precio_venta, p.id, p.precio_venta * (1 + ((v.seq + k.j) % 4)), v.id,
       CASE WHEN v.seq % 20 = 0 THEN NULL ELSE p.precio_compra END
FROM tmp_venta v CROSS JOIN k JOIN tmp_prod p ON p.seq = ((v.seq * 3 + k.j) % 100) + 1;

UPDATE ventas v JOIN (SELECT iv.venta_id, SUM(iv.subtotal) AS s FROM items_venta iv
    JOIN ventas vv ON vv.id = iv.venta_id WHERE vv.usuario_id = @uid GROUP BY iv.venta_id) x ON x.venta_id = v.id
SET v.total_venta = x.s WHERE v.usuario_id = @uid;

UPDATE ventas v JOIN tmp_venta t ON t.id = v.id JOIN tmp_cli c ON c.seq = (t.seq % 30) + 1
SET v.cliente_id = c.id, v.nombre_cliente = c.nombre WHERE t.tipo_pago = 'CREDITO';

-- 300 fiados de las ventas a credito activas, vencen 30 dias despues de la venta
INSERT INTO creditos (descripcion, estado, fecha_credito, fecha_vencimiento, monto_pagado, monto_total, nombre_cliente,
                      telefono_cliente, usuario_id, venta_id, cliente_id)
SELECT 'Fiado de venta', 'PENDIENTE', v.fecha_venta, DATE(v.fecha_venta) + INTERVAL 30 DAY, 0, v.total_venta,
       v.nombre_cliente, NULL, @uid, v.id, v.cliente_id
FROM ventas v WHERE v.usuario_id = @uid AND v.tipo_pago = 'CREDITO' AND v.estado = 'ACTIVA'
ORDER BY v.id LIMIT 300;

CREATE TEMPORARY TABLE tmp_cred AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id, monto_total, fecha_credito FROM creditos WHERE usuario_id = @uid;

-- Abonos: seq % 3 = 0 un abono del 30%; seq % 3 = 1 dos abonos que lo pagan completo; seq % 3 = 2 sin abonos
INSERT INTO pagos_credito (credito_id, monto, fecha_pago, observaciones)
SELECT id, ROUND(monto_total * 0.3, 2), LEAST(fecha_credito + INTERVAL 5 DAY, NOW(6)), NULL FROM tmp_cred WHERE seq % 3 = 0;
INSERT INTO pagos_credito (credito_id, monto, fecha_pago, observaciones)
SELECT id, ROUND(monto_total / 2, 2), LEAST(fecha_credito + INTERVAL 3 DAY, NOW(6)), NULL FROM tmp_cred WHERE seq % 3 = 1;
INSERT INTO pagos_credito (credito_id, monto, fecha_pago, observaciones)
SELECT id, monto_total - ROUND(monto_total / 2, 2), LEAST(fecha_credito + INTERVAL 10 DAY, NOW(6)), NULL FROM tmp_cred WHERE seq % 3 = 1;

UPDATE creditos c JOIN (SELECT pc.credito_id, SUM(pc.monto) AS s FROM pagos_credito pc
    JOIN creditos cc ON cc.id = pc.credito_id WHERE cc.usuario_id = @uid GROUP BY pc.credito_id) x ON x.credito_id = c.id
SET c.monto_pagado = x.s WHERE c.usuario_id = @uid;
UPDATE creditos SET estado = CASE
    WHEN monto_pagado >= monto_total THEN 'PAGADO_TOTAL'
    WHEN fecha_vencimiento < CURDATE() THEN 'VENCIDO'
    WHEN monto_pagado > 0 THEN 'PAGADO_PARCIAL'
    ELSE 'PENDIENTE' END
WHERE usuario_id = @uid;

-- 200 compras en los ultimos 12 meses, 2 items cada una; 1 de cada 4 sin proveedor
INSERT INTO compras (usuario_id, proveedor_id, total, observaciones, fecha_compra)
WITH RECURSIVE n AS (SELECT 1 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 200)
SELECT @uid, CASE WHEN n.i % 4 = 0 THEN NULL ELSE pr.id END, 0, NULL,
       CURDATE() - INTERVAL ((n.i * 2) % 365) DAY + INTERVAL 7 HOUR
FROM n JOIN tmp_prov pr ON pr.seq = (n.i % 5) + 1 ORDER BY n.i;

CREATE TEMPORARY TABLE tmp_compra AS
SELECT ROW_NUMBER() OVER (ORDER BY id) AS seq, id FROM compras WHERE usuario_id = @uid;

INSERT INTO items_compra (compra_id, producto_id, nombre_producto, cantidad, precio_unitario, subtotal)
WITH RECURSIVE k AS (SELECT 1 AS j UNION ALL SELECT j + 1 FROM k WHERE j < 2)
SELECT c.id, p.id, p.nombre, 10 + k.j, p.precio_compra, p.precio_compra * (10 + k.j)
FROM tmp_compra c CROSS JOIN k JOIN tmp_prod p ON p.seq = ((c.seq * 2 + k.j) % 100) + 1;

UPDATE compras c JOIN (SELECT ic.compra_id, SUM(ic.subtotal) AS s FROM items_compra ic
    JOIN compras cc ON cc.id = ic.compra_id WHERE cc.usuario_id = @uid GROUP BY ic.compra_id) x ON x.compra_id = c.id
SET c.total = x.s WHERE c.usuario_id = @uid;

COMMIT;

SELECT 'productos', COUNT(*) FROM productos WHERE usuario_id = @uid
UNION ALL SELECT 'ventas', COUNT(*) FROM ventas WHERE usuario_id = @uid
UNION ALL SELECT 'items_venta', COUNT(*) FROM items_venta iv JOIN ventas v ON v.id = iv.venta_id WHERE v.usuario_id = @uid
UNION ALL SELECT 'compras', COUNT(*) FROM compras WHERE usuario_id = @uid
UNION ALL SELECT 'items_compra', COUNT(*) FROM items_compra ic JOIN compras c ON c.id = ic.compra_id WHERE c.usuario_id = @uid
UNION ALL SELECT 'creditos', COUNT(*) FROM creditos WHERE usuario_id = @uid
UNION ALL SELECT 'pagos_credito', COUNT(*) FROM pagos_credito pc JOIN creditos c ON c.id = pc.credito_id WHERE c.usuario_id = @uid;
"@
    $inicio = Get-Date
    $salida = $sql | & $MySqlPath $defaultsArg -u $DbUser -N -B $Database 2>&1
    $ok = ($LASTEXITCODE -eq 0)
    if (-not $ok) { Write-Host ($salida -join "`n") -ForegroundColor Red }
    Write-Paso $ok ("Datos de volumen insertados en {0:N1} s." -f ((Get-Date) - $inicio).TotalSeconds)
    if (-not $ok) { exit 1 }
    $salida | ForEach-Object { Write-Host "  $_" }
}
finally {
    Remove-Item -Path $optionsFile -Force -ErrorAction SilentlyContinue
}

Write-Host ""
Write-Host "Usuario: $email  /  Contraseña: $clave  /  id: $usuarioId" -ForegroundColor Cyan

# --- 3. Medición opcional del resumen ---
if ($Medir) {
    $headers = @{ Authorization = "Bearer $token" }
    $url = "$BaseUrl/api/dashboard/resumen"
    $null = Invoke-WebRequest -Uri $url -Headers $headers -UseBasicParsing   # calentamiento
    $tiempos = @()
    for ($i = 1; $i -le $Mediciones; $i++) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $r = Invoke-WebRequest -Uri $url -Headers $headers -UseBasicParsing
        $sw.Stop()
        if ([int]$r.StatusCode -ne 200) { Write-Paso $false "Medición $i respondió $($r.StatusCode)"; exit 1 }
        $tiempos += $sw.Elapsed.TotalMilliseconds
    }
    $estad = $tiempos | Measure-Object -Average -Minimum -Maximum
    Write-Host ("Resumen del dashboard, {0} medidas: promedio {1:N1} ms, mínimo {2:N1} ms, máximo {3:N1} ms" -f `
        $Mediciones, $estad.Average, $estad.Minimum, $estad.Maximum) -ForegroundColor Cyan
    Write-Paso ($estad.Maximum -lt 2000) "Máximo por debajo de 2 s (HU-DASH-01 CA-06)."
}
exit 0
