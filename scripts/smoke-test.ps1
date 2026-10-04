<#
.SYNOPSIS
    Smoke test de AgroSIG. Bloque 1: aislamiento multi-tenant y códigos HTTP
    correctos (401 sin token, 401 login malo, 404 entre usuarios).
    Bloque 2: categorías y productos (duplicados, búsqueda/filtro, aislamiento,
    estado de stock calculado).
    Repetible: usa correos con sufijo de fecha/hora en cada corrida.
#>
param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Continue"
$global:fallos = 0
$global:total = 0

function Invoke-Api {
    param($Method, $Url, $BodyObj = $null, $Token = $null)
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Uri = $Url; Method = $Method; Headers = $headers; UseBasicParsing = $true; ErrorAction = "Stop" }
    if ($null -ne $BodyObj) {
        $params["Body"] = ($BodyObj | ConvertTo-Json -Depth 10)
        $params["ContentType"] = "application/json"
    }
    try {
        $resp = Invoke-WebRequest @params
        $parsed = $null
        if ($resp.Content) { try { $parsed = $resp.Content | ConvertFrom-Json } catch {} }
        return [PSCustomObject]@{ Status = [int]$resp.StatusCode; Body = $parsed }
    } catch {
        $status = $null
        $parsed = $null
        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
            try {
                $stream = $_.Exception.Response.GetResponseStream()
                $reader = New-Object System.IO.StreamReader($stream)
                $texto = $reader.ReadToEnd()
                if ($texto) { $parsed = $texto | ConvertFrom-Json }
            } catch {}
        }
        return [PSCustomObject]@{ Status = $status; Body = $parsed }
    }
}

function Assert-Status($nombre, $esperado, $real) {
    $global:total++
    if ($real -eq $esperado) {
        Write-Host "[PASS] $nombre (status $real)" -ForegroundColor Green
    } else {
        Write-Host "[FAIL] $nombre - esperado $esperado, obtuvo $real" -ForegroundColor Red
        $global:fallos++
    }
}

function Assert-Verdadero($nombre, $condicion, $detalle = "") {
    $global:total++
    if ($condicion) {
        Write-Host "[PASS] $nombre" -ForegroundColor Green
    } else {
        Write-Host "[FAIL] $nombre $detalle" -ForegroundColor Red
        $global:fallos++
    }
}

$sufijo = Get-Date -Format "yyyyMMddHHmmss"
$emailA = "smoketestA_$sufijo@agrosig.test"
$emailB = "smoketestB_$sufijo@agrosig.test"
$clave = "Clave123456"
Assert-Verdadero "0. La contraseña de prueba tiene al menos 8 caracteres" ($clave.Length -ge 8) "(longitud: $($clave.Length))"

# 1-2. Registrar A y B
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/registro" -BodyObj @{ nombre = "Smoke Test A"; email = $emailA; contrasena = $clave }
Assert-Status "1. Registrar usuario A" 201 $r.Status
$tokenA = $r.Body.datos.token

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/registro" -BodyObj @{ nombre = "Smoke Test B"; email = $emailB; contrasena = $clave }
Assert-Status "2. Registrar usuario B" 201 $r.Status

# 3-4. Login A y B
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/login" -BodyObj @{ email = $emailA; contrasena = $clave }
Assert-Status "3. Login usuario A" 200 $r.Status
$tokenA = $r.Body.datos.token

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/login" -BodyObj @{ email = $emailB; contrasena = $clave }
Assert-Status "4. Login usuario B" 200 $r.Status
$tokenB = $r.Body.datos.token

# 5. GET protegido sin token
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos"
Assert-Status "5. GET productos sin token" 401 $r.Status

# 6. Login con password incorrecto
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/login" -BodyObj @{ email = $emailA; contrasena = "claveIncorrecta" }
Assert-Status "6. Login con password incorrecto" 401 $r.Status
$mensajeEsperado = "Correo o contrase$([char]0x00F1)a incorrectos"
Assert-Verdadero "6b. Mensaje exacto de credenciales incorrectas" ($r.Body.mensaje -eq $mensajeEsperado) "(obtuvo: '$($r.Body.mensaje)')"

# 7. A crea un producto
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Smoke Test"; descripcion = "Generado por smoke-test.ps1"
    precioCompra = 10000; precioVenta = 15000; stockActual = 20; stockMinimo = 5; unidadMedida = "bulto"
}
Assert-Status "7. A crea un producto" 201 $r.Status
$productoIdA = $r.Body.datos.id

# 8. B lista productos: no debe incluir el de A
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos" -Token $tokenB
$incluyeProductoDeA = $false
if ($r.Body.datos) { $incluyeProductoDeA = [bool]($r.Body.datos | Where-Object { $_.id -eq $productoIdA }) }
Assert-Verdadero "8. B no ve el producto de A en su listado" (-not $incluyeProductoDeA)

# 9-11. B intenta GET/PUT/DELETE sobre el producto de A
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoIdA" -Token $tokenB
Assert-Status "9. B hace GET al producto de A" 404 $r.Status

$r = Invoke-Api -Method Put -Url "$BaseUrl/api/inventario/productos/$productoIdA" -Token $tokenB -BodyObj @{
    nombre = "Intento de edicion de B"; precioCompra = 1; precioVenta = 2; stockActual = 1
}
Assert-Status "10. B hace PUT al producto de A" 404 $r.Status

$r = Invoke-Api -Method Delete -Url "$BaseUrl/api/inventario/productos/$productoIdA" -Token $tokenB
Assert-Status "11. B hace DELETE al producto de A" 404 $r.Status

# 12. B intenta registrar una venta usando el producto de A
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenB -BodyObj @{
    nombreCliente = "Cliente de prueba B"; tipoPago = "CONTADO"
    items = @(@{ productoId = $productoIdA; cantidad = 1 })
}
Assert-Status "12. B registra venta con producto de A" 404 $r.Status

# 13. A crea un credito, B intenta pagarlo, el saldo de A no debe cambiar
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos" -Token $tokenA -BodyObj @{
    nombreCliente = "Cliente Credito Smoke Test"; montoTotal = 50000
}
Assert-Status "13a. A crea un credito" 201 $r.Status
$creditoIdA = $r.Body.datos.id
$montoTotalA = $r.Body.datos.montoTotal

$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/creditos/$creditoIdA/pago?monto=10000" -Token $tokenB
Assert-Status "13b. B intenta pagar el credito de A" 404 $r.Status

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$creditoTrasIntento = $null
if ($r.Body.datos) { $creditoTrasIntento = $r.Body.datos | Where-Object { $_.id -eq $creditoIdA } }
$saldoIntacto = $creditoTrasIntento -and ($creditoTrasIntento.montoPagado -eq 0) -and ($creditoTrasIntento.saldoPendiente -eq $montoTotalA)
Assert-Verdadero "13c. El saldo del credito de A no cambio tras el intento de B" $saldoIntacto

# ===== Bloque 2: categorías y productos =====

# 14. A crea una categoría
$nombreCategoria = "Concentrados Smoke $sufijo"
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/categorias" -Token $tokenA -BodyObj @{ nombre = $nombreCategoria }
Assert-Status "14. A crea una categoria" 201 $r.Status
$categoriaIdA = $r.Body.datos.id

# 15. A intenta crear la misma categoría otra vez -> 409
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/categorias" -Token $tokenA -BodyObj @{ nombre = $nombreCategoria }
Assert-Status "15. Categoria duplicada para el mismo usuario" 409 $r.Status

# 16. A crea un producto con esa categoría; la respuesta debe traer el nombre de la categoria
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Con Categoria $sufijo"; precioCompra = 5000; precioVenta = 8000
    stockActual = 10; stockMinimo = 3; unidadMedida = "kg"; categoriaId = $categoriaIdA
}
Assert-Status "16a. A crea un producto con categoria" 201 $r.Status
$productoConCategoriaId = $r.Body.datos.id
Assert-Verdadero "16b. El producto trae el nombre de categoria correcto" ($r.Body.datos.categoriaNombre -eq $nombreCategoria) "(obtuvo: '$($r.Body.datos.categoriaNombre)')"

# 17. A intenta crear otro producto ACTIVO con el mismo nombre -> 409
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Con Categoria $sufijo"; precioCompra = 1; precioVenta = 2; stockActual = 1
}
Assert-Status "17. Producto duplicado (mismo usuario, mismo nombre activo)" 409 $r.Status

# 18. Busqueda por nombre devuelve el producto esperado
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos?search=Con+Categoria+$sufijo" -Token $tokenA
$encontradoPorBusqueda = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $productoConCategoriaId })
Assert-Verdadero "18. Busqueda por nombre encuentra el producto" ([bool]$encontradoPorBusqueda)

# 19. Filtro por categoria devuelve solo productos de esa categoria
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos?categoriaId=$categoriaIdA" -Token $tokenA
$soloEsaCategoria = $r.Body.datos -and (@($r.Body.datos | Where-Object { $_.categoriaId -ne $categoriaIdA }).Count -eq 0) -and (@($r.Body.datos).Count -ge 1)
Assert-Verdadero "19. Filtro por categoria devuelve solo esa categoria" ([bool]$soloEsaCategoria)

# 20. B no ve la categoria de A en su listado
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/categorias" -Token $tokenB
$bVeCategoriaDeA = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $categoriaIdA })
Assert-Verdadero "20. B no ve la categoria de A en su listado" (-not $bVeCategoriaDeA)

# 21. B intenta PUT/DELETE sobre la categoria de A -> 404
$r = Invoke-Api -Method Put -Url "$BaseUrl/api/inventario/categorias/$categoriaIdA" -Token $tokenB -BodyObj @{ nombre = "Intento de B" }
Assert-Status "21a. B hace PUT a la categoria de A" 404 $r.Status

$r = Invoke-Api -Method Delete -Url "$BaseUrl/api/inventario/categorias/$categoriaIdA" -Token $tokenB
Assert-Status "21b. B hace DELETE a la categoria de A" 404 $r.Status

# 22. Estado de stock calculado: NORMAL, STOCK_BAJO y SIN_STOCK
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoIdA" -Token $tokenA
Assert-Verdadero "22a. Producto con stock normal -> estado NORMAL" ($r.Body.datos.estado -eq "NORMAL") "(obtuvo: '$($r.Body.datos.estado)')"

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Stock Bajo $sufijo"; precioCompra = 1000; precioVenta = 2000; stockActual = 3; stockMinimo = 5
}
Assert-Verdadero "22b. Producto con stock <= minimo -> estado STOCK_BAJO" ($r.Body.datos.estado -eq "STOCK_BAJO") "(obtuvo: '$($r.Body.datos.estado)')"

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Sin Stock $sufijo"; precioCompra = 1000; precioVenta = 2000; stockActual = 0; stockMinimo = 5
}
Assert-Verdadero "22c. Producto con stock 0 -> estado SIN_STOCK" ($r.Body.datos.estado -eq "SIN_STOCK") "(obtuvo: '$($r.Body.datos.estado)')"

# ===== Bloque 4: ventas =====

# 23. A crea un producto dedicado para las pruebas de venta (stock=10)
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Venta Test $sufijo"; precioCompra = 3000; precioVenta = 5000; stockActual = 10; stockMinimo = 2
}
Assert-Status "23. A crea producto para pruebas de venta" 201 $r.Status
$productoVentaId = $r.Body.datos.id

# 24. A vende de contado 3 unidades -> 201, stock baja a 7
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenA -BodyObj @{
    tipoPago = "CONTADO"; items = @(@{ productoId = $productoVentaId; cantidad = 3 })
}
Assert-Status "24a. A vende de contado" 201 $r.Status
$ventaContadoId = $r.Body.datos.id

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoVentaId" -Token $tokenA
Assert-Verdadero "24b. Stock baja correctamente tras venta contado (10-3=7)" ($r.Body.datos.stockActual -eq 7) "(obtuvo: $($r.Body.datos.stockActual))"

# 25. A intenta vender mas de lo disponible -> 409, y el stock no cambia (rollback)
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenA -BodyObj @{
    tipoPago = "CONTADO"; items = @(@{ productoId = $productoVentaId; cantidad = 999 })
}
Assert-Status "25a. Venta con stock insuficiente" 409 $r.Status

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoVentaId" -Token $tokenA
Assert-Verdadero "25b. Stock no cambio tras venta rechazada (rollback)" ($r.Body.datos.stockActual -eq 7) "(obtuvo: $($r.Body.datos.stockActual))"

# 26. Venta a credito sin cliente -> 409
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenA -BodyObj @{
    tipoPago = "CREDITO"; items = @(@{ productoId = $productoVentaId; cantidad = 1 })
}
Assert-Status "26. Venta a credito sin cliente" 409 $r.Status

# 27. A crea un cliente y vende a credito con el
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/clientes" -Token $tokenA -BodyObj @{ nombre = "Cliente Venta Test $sufijo"; telefono = "3000000000" }
Assert-Status "27a. A crea un cliente" 201 $r.Status
$clienteVentaId = $r.Body.datos.id

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenA -BodyObj @{
    tipoPago = "CREDITO"; clienteId = $clienteVentaId; items = @(@{ productoId = $productoVentaId; cantidad = 2 })
}
Assert-Status "27b. A vende a credito con cliente" 201 $r.Status
$ventaCreditoId = $r.Body.datos.id
$totalVentaCredito = $r.Body.datos.totalVenta

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$creditoAuto = $r.Body.datos | Where-Object { $_.ventaId -eq $ventaCreditoId }
Assert-Verdadero "27c. Se creo un credito automatico con el monto correcto" ($creditoAuto -and ($creditoAuto.montoTotal -eq $totalVentaCredito)) "(obtuvo: $($creditoAuto.montoTotal), esperado: $totalVentaCredito)"

# 27d-f. periodo=hoy/semana/mes deben incluir la venta recien creada (cableado end-to-end;
# el borde exacto del calendario ya lo cubre VentaServicioImplTest con reloj fijo, no esto)
foreach ($periodoCheck in @(
    @{ nombre = "27d"; periodo = "hoy" },
    @{ nombre = "27e"; periodo = "semana" },
    @{ nombre = "27f"; periodo = "mes" }
)) {
    $r = Invoke-Api -Method Get -Url "$BaseUrl/api/ventas?periodo=$($periodoCheck.periodo)" -Token $tokenA
    $incluyeVenta = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $ventaCreditoId })
    Assert-Verdadero "$($periodoCheck.nombre). periodo=$($periodoCheck.periodo) incluye la venta de hoy" ([bool]$incluyeVenta)
}

# 28. B no puede anular la venta de A
$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaContadoId/anular" -Token $tokenB
Assert-Status "28. B intenta anular la venta de A" 404 $r.Status

# 29. A anula su venta de contado -> el stock vuelve a 10
$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaContadoId/anular" -Token $tokenA
Assert-Status "29a. A anula su venta de contado" 200 $r.Status

# Nota: entre el paso 24 y este, el paso 27b ya vendió 2 unidades más del mismo producto a crédito
# (7 - 2 = 5), así que anular la venta de contado (+3) debe dejar el stock en 8, no en 10.
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoVentaId" -Token $tokenA
Assert-Verdadero "29b. Stock revertido tras anular (5+3=8)" ($r.Body.datos.stockActual -eq 8) "(obtuvo: $($r.Body.datos.stockActual))"

# 30. Anular la misma venta otra vez -> 409
$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaContadoId/anular" -Token $tokenA
Assert-Status "30. Anular una venta ya anulada" 409 $r.Status

# 31. Abonar al credito de la venta a credito, luego intentar anular esa venta -> 409 con mensaje exacto
$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/creditos/$($creditoAuto.id)/pago?monto=1000" -Token $tokenA
Assert-Status "31a. A abona al credito de la venta a credito" 200 $r.Status

$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaCreditoId/anular" -Token $tokenA
Assert-Status "31b. Anular venta con abonos" 409 $r.Status
$mensajeAbonos = "Esta venta tiene abonos registrados; gestiona el cr$([char]0x00E9)dito primero"
Assert-Verdadero "31c. Mensaje exacto de venta con abonos" ($r.Body.mensaje -eq $mensajeAbonos) "(obtuvo: '$($r.Body.mensaje)')"

# 32. Otra venta a credito SIN abonos: al anularla, el credito debe pasar a ANULADO
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenA -BodyObj @{
    tipoPago = "CREDITO"; clienteId = $clienteVentaId; items = @(@{ productoId = $productoVentaId; cantidad = 1 })
}
$ventaCredito2Id = $r.Body.datos.id
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$credito2Id = ($r.Body.datos | Where-Object { $_.ventaId -eq $ventaCredito2Id }).id

$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaCredito2Id/anular" -Token $tokenA
Assert-Status "32a. Anular venta a credito sin abonos" 200 $r.Status

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$credito2Estado = ($r.Body.datos | Where-Object { $_.id -eq $credito2Id }).estado
Assert-Verdadero "32b. El credito paso a estado ANULADO" ($credito2Estado -eq "ANULADO") "(obtuvo: '$credito2Estado')"

# --- Resumen ---
Write-Host ""
$exitosos = $global:total - $global:fallos
Write-Host "$exitosos/$global:total casos OK" -ForegroundColor Cyan
if ($global:fallos -gt 0) {
    Write-Host "$global:fallos caso(s) fallaron." -ForegroundColor Red
    exit 1
} else {
    Write-Host "Todos los casos pasaron." -ForegroundColor Green
    exit 0
}
