<#
.SYNOPSIS
    Smoke test de AgroSIG. Bloque 1: aislamiento multi-tenant y códigos HTTP
    correctos (401 sin token, 401 login malo, 404 entre usuarios).
    Bloque 2: categorías y productos (duplicados, búsqueda/filtro, aislamiento,
    estado de stock calculado).
    Bloque 4: ventas y anulación. Bloque b: proveedores y compras (stock y
    costo, validaciones, rollback, filtros, aislamiento).
    Bloque c: abonos con historial, cartera filtrada con total, detalle de
    crédito y edición de clientes (el job de vencidos se verifica aparte).
    Bloque d: resumen del dashboard con cifras exactas sobre datos conocidos
    y aislamiento (un usuario nuevo sin datos ve todo en cero).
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

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenB -BodyObj @{ monto = 10000 }
Assert-Status "13b. B intenta pagar el credito de A" 404 $r.Status

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$creditoTrasIntento = $null
if ($r.Body.datos.creditos) { $creditoTrasIntento = $r.Body.datos.creditos | Where-Object { $_.id -eq $creditoIdA } }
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
$creditoAuto = $r.Body.datos.creditos | Where-Object { $_.ventaId -eq $ventaCreditoId }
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
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$($creditoAuto.id)/pagos" -Token $tokenA -BodyObj @{ monto = 1000 }
Assert-Status "31a. A abona al credito de la venta a credito" 201 $r.Status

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
$credito2Id = ($r.Body.datos.creditos | Where-Object { $_.ventaId -eq $ventaCredito2Id }).id

$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$ventaCredito2Id/anular" -Token $tokenA
Assert-Status "32a. Anular venta a credito sin abonos" 200 $r.Status

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$credito2Id" -Token $tokenA
$credito2Estado = $r.Body.datos.estado
Assert-Verdadero "32b. El credito paso a estado ANULADO" ($credito2Estado -eq "ANULADO") "(obtuvo: '$credito2Estado')"

# ===== Bloque b: compras y proveedores =====

# 33. A crea un proveedor
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras/proveedores" -Token $tokenA -BodyObj @{
    nombre = "Proveedor Smoke $sufijo"; telefono = "3001112233"; productosQueSuministra = "Concentrados"
}
Assert-Status "33. A crea un proveedor" 201 $r.Status
$proveedorIdA = $r.Body.datos.id

# 34. B no ve el proveedor de A en su listado
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras/proveedores" -Token $tokenB
$bVeProveedorDeA = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $proveedorIdA })
Assert-Verdadero "34. B no ve el proveedor de A en su listado" ((-not $bVeProveedorDeA) -and $r.Status -eq 200) "(status $($r.Status))"

# 35. B intenta PUT/DELETE sobre el proveedor de A -> 404
$r = Invoke-Api -Method Put -Url "$BaseUrl/api/compras/proveedores/$proveedorIdA" -Token $tokenB -BodyObj @{ nombre = "Intento de B" }
Assert-Status "35a. B hace PUT al proveedor de A" 404 $r.Status
$r = Invoke-Api -Method Delete -Url "$BaseUrl/api/compras/proveedores/$proveedorIdA" -Token $tokenB
Assert-Status "35b. B hace DELETE al proveedor de A" 404 $r.Status

# 36. A crea un producto (stock 10, costo 3000) y le compra 5 a 3500 -> stock 15 y costo 3500
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Compra Test $sufijo"; precioCompra = 3000; precioVenta = 5000; stockActual = 10; stockMinimo = 2
}
Assert-Status "36a. A crea producto para pruebas de compra" 201 $r.Status
$productoCompraId = $r.Body.datos.id

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    proveedorId = $proveedorIdA; observaciones = "Compra smoke"
    items = @(@{ productoId = $productoCompraId; cantidad = 5; precioUnitario = 3500 })
}
Assert-Status "36b. A registra compra con proveedor" 201 $r.Status
$compraIdA = $r.Body.datos.id
Assert-Verdadero "36c. Total de la compra (5 x 3500 = 17500)" ($r.Body.datos.total -eq 17500) "(obtuvo: $($r.Body.datos.total))"

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoCompraId" -Token $tokenA
Assert-Verdadero "36d. Stock sube tras la compra (10+5=15)" ($r.Body.datos.stockActual -eq 15) "(obtuvo: $($r.Body.datos.stockActual))"
Assert-Verdadero "36e. precioCompra actualizado al ultimo costo (3500)" ($r.Body.datos.precioCompra -eq 3500) "(obtuvo: $($r.Body.datos.precioCompra))"

# 37. Compra sin proveedor -> 201, stock 15+1=16
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 1; precioUnitario = 3600 })
}
Assert-Status "37a. A registra compra sin proveedor" 201 $r.Status
Assert-Verdadero "37b. La compra queda sin proveedor" ($null -eq $r.Body.datos.proveedorId)

# 38. Validaciones -> 400
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 0; precioUnitario = 3500 })
}
Assert-Status "38a. Compra con cantidad 0" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 1; precioUnitario = 0 })
}
Assert-Status "38b. Compra con precio 0" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 100001; precioUnitario = 3500 })
}
Assert-Status "38c. Compra con cantidad mayor a 100.000" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = "abc"; precioUnitario = 3500 })
}
Assert-Status "38d. Compra con cantidad no numerica (JSON mal formado)" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 100000; precioUnitario = 99999999 })
}
Assert-Status "38e. Compra con total que no cabe en la base -> 409 (no 500)" 409 $r.Status

# 39. B no puede comprar con el producto ni con el proveedor de A -> 404
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenB -BodyObj @{
    items = @(@{ productoId = $productoCompraId; cantidad = 1; precioUnitario = 100 })
}
Assert-Status "39a. B compra con producto de A" 404 $r.Status

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenB -BodyObj @{
    nombre = "Producto B Compra $sufijo"; precioCompra = 100; precioVenta = 200; stockActual = 1; stockMinimo = 0
}
$productoIdB = $r.Body.datos.id
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenB -BodyObj @{
    proveedorId = $proveedorIdA; items = @(@{ productoId = $productoIdB; cantidad = 1; precioUnitario = 100 })
}
Assert-Status "39b. B compra con proveedor de A" 404 $r.Status

# 40. Producto desactivado -> 409, y rollback: el stock del primer item (valido) no cambia
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenA -BodyObj @{
    nombre = "Producto Desactivado Compra $sufijo"; precioCompra = 1000; precioVenta = 2000; stockActual = 4; stockMinimo = 1
}
$productoDesactivadoId = $r.Body.datos.id
$r = Invoke-Api -Method Delete -Url "$BaseUrl/api/inventario/productos/$productoDesactivadoId" -Token $tokenA
Assert-Verdadero "40a. A desactiva un producto" ($r.Status -eq 200 -or $r.Status -eq 204) "(status $($r.Status))"

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(@{ productoId = $productoDesactivadoId; cantidad = 1; precioUnitario = 1000 })
}
Assert-Status "40b. Compra de un producto desactivado" 409 $r.Status

$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    items = @(
        @{ productoId = $productoCompraId; cantidad = 7; precioUnitario = 9999 },
        @{ productoId = $productoDesactivadoId; cantidad = 1; precioUnitario = 1000 }
    )
}
Assert-Status "40c. Compra con item valido + item desactivado" 409 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/inventario/productos/$productoCompraId" -Token $tokenA
Assert-Verdadero "40d. Rollback: stock y costo del primer item sin cambio (16, 3600)" (($r.Body.datos.stockActual -eq 16) -and ($r.Body.datos.precioCompra -eq 3600)) "(obtuvo: stock $($r.Body.datos.stockActual), costo $($r.Body.datos.precioCompra))"

# 41. Filtros del listado
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras?proveedorId=$proveedorIdA" -Token $tokenA
$soloEseProveedor = $r.Body.datos -and (@($r.Body.datos | Where-Object { $_.proveedorId -ne $proveedorIdA }).Count -eq 0) -and ($r.Body.datos | Where-Object { $_.id -eq $compraIdA })
Assert-Verdadero "41a. Filtro por proveedor devuelve solo sus compras e incluye la de hoy" ([bool]$soloEseProveedor)

# "Hoy" en America/Bogota, igual que el Clock del backend (no la zona del PC)
$hoy = [System.TimeZoneInfo]::ConvertTimeBySystemTimeZoneId((Get-Date), "SA Pacific Standard Time").ToString("yyyy-MM-dd")
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras?desde=$hoy&hasta=$hoy" -Token $tokenA
$incluyeCompraHoy = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $compraIdA })
Assert-Verdadero "41b. desde=hoy&hasta=hoy incluye la compra de hoy" ([bool]$incluyeCompraHoy)

$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras" -Token $tokenB
$bVeCompraDeA = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $compraIdA })
Assert-Verdadero "41c. B no ve la compra de A en su listado" (-not $bVeCompraDeA)

# 42. Detalle de la compra con sus items; B -> 404
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras/$compraIdA" -Token $tokenA
Assert-Status "42a. A consulta el detalle de su compra" 200 $r.Status
$itemDetalle = @($r.Body.datos.items)[0]
Assert-Verdadero "42b. El detalle trae el item y el proveedor" (($itemDetalle.productoId -eq $productoCompraId) -and ($itemDetalle.cantidad -eq 5) -and ($r.Body.datos.proveedorNombre -eq "Proveedor Smoke $sufijo"))
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras/$compraIdA" -Token $tokenB
Assert-Status "42c. B consulta la compra de A" 404 $r.Status

# 43. Fecha con formato invalido -> 400 (no 500)
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras?desde=abc" -Token $tokenA
Assert-Status "43. Filtro desde con formato invalido" 400 $r.Status

# 44. A desactiva su proveedor: desaparece del listado y no se puede usar en compras nuevas
$r = Invoke-Api -Method Delete -Url "$BaseUrl/api/compras/proveedores/$proveedorIdA" -Token $tokenA
Assert-Status "44a. A desactiva su proveedor" 200 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/compras/proveedores" -Token $tokenA
$sigueListado = $r.Body.datos -and ($r.Body.datos | Where-Object { $_.id -eq $proveedorIdA })
Assert-Verdadero "44b. El proveedor desactivado no aparece en el listado" (-not $sigueListado)
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenA -BodyObj @{
    proveedorId = $proveedorIdA; items = @(@{ productoId = $productoCompraId; cantidad = 1; precioUnitario = 3500 })
}
Assert-Status "44c. Compra con proveedor desactivado" 409 $r.Status

# ===== Bloque c: creditos (abonos con historial, cartera, clientes) =====

# 45. A abona con observaciones al credito del paso 13 (50.000) y el abono queda en el historial
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA -BodyObj @{ monto = 20000; observaciones = "Abono en efectivo smoke" }
Assert-Status "45a. A abona con observaciones" 201 $r.Status
Assert-Verdadero "45b. Saldo y estado tras el abono (30000, PAGADO_PARCIAL)" (($r.Body.datos.saldoPendiente -eq 30000) -and ($r.Body.datos.estado -eq "PAGADO_PARCIAL")) "(obtuvo: $($r.Body.datos.saldoPendiente), $($r.Body.datos.estado))"
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA
Assert-Status "45c. A consulta el historial de abonos" 200 $r.Status
$pagos = @($r.Body.datos)
Assert-Verdadero "45d. El historial tiene 1 abono con monto, observacion y fecha" (($pagos.Count -eq 1) -and ($pagos[0].monto -eq 20000) -and ($pagos[0].observaciones -eq "Abono en efectivo smoke") -and $pagos[0].fechaPago) "(obtuvo: $($pagos.Count) abono(s))"

# 46. Validaciones y reglas del abono
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA -BodyObj @{ monto = 0 }
Assert-Status "46a. Abono de 0" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA -BodyObj @{ observaciones = "sin monto" }
Assert-Status "46b. Abono sin monto" 400 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA -BodyObj @{ monto = 30001 }
Assert-Status "46c. Abono mayor al saldo" 409 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$credito2Id/pagos" -Token $tokenA -BodyObj @{ monto = 100 }
Assert-Status "46d. Abono a un fiado anulado" 409 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA
Assert-Verdadero "46e. Los abonos rechazados no quedaron en el historial" (@($r.Body.datos).Count -eq 1) "(obtuvo: $(@($r.Body.datos).Count))"

# 47. Aislamiento: B no ve el detalle ni el historial de A
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$creditoIdA" -Token $tokenB
Assert-Status "47a. B consulta el credito de A" 404 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenB
Assert-Status "47b. B consulta los abonos de A" 404 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/$creditoIdA" -Token $tokenA
Assert-Verdadero "47c. A consulta el detalle de su credito" (($r.Status -eq 200) -and ($r.Body.datos.id -eq $creditoIdA) -and ($r.Body.datos.montoPagado -eq 20000))

# 48. A paga el resto: queda PAGADO_TOTAL y sale de la cartera activa
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$creditoIdA/pagos" -Token $tokenA -BodyObj @{ monto = 30000 }
Assert-Verdadero "48a. Abono final deja el credito PAGADO_TOTAL" (($r.Status -eq 201) -and ($r.Body.datos.estado -eq "PAGADO_TOTAL") -and ($r.Body.datos.saldoPendiente -eq 0)) "(status $($r.Status), $($r.Body.datos.estado))"
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos?estado=PAGADO_TOTAL" -Token $tokenA
$listaPagados = @($r.Body.datos.creditos)
$totalConPagados = [decimal]$r.Body.datos.totalCarteraPendiente
Assert-Verdadero "48b. estado=PAGADO_TOTAL trae solo pagados e incluye el de A" ([bool]($listaPagados | Where-Object { $_.id -eq $creditoIdA }) -and (@($listaPagados | Where-Object { $_.estado -ne "PAGADO_TOTAL" }).Count -eq 0))
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenA
$cartera = $r.Body.datos
Assert-Verdadero "48c. Sin filtro, el credito pagado no aparece" (-not ($cartera.creditos | Where-Object { $_.id -eq $creditoIdA }))

# 49. Sin filtro no aparece el ANULADO; con estado=ALL si
Assert-Verdadero "49a. Sin filtro, el credito anulado no aparece" (-not ($cartera.creditos | Where-Object { $_.id -eq $credito2Id }))
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos?estado=ALL" -Token $tokenA
$listaTodos = @($r.Body.datos.creditos)
$totalConAll = [decimal]$r.Body.datos.totalCarteraPendiente
Assert-Verdadero "49b. estado=ALL incluye el anulado y el pagado" ([bool]($listaTodos | Where-Object { $_.id -eq $credito2Id }) -and [bool]($listaTodos | Where-Object { $_.id -eq $creditoIdA }))

# 50. Estado invalido -> 400
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos?estado=xyz" -Token $tokenA
Assert-Status "50. Filtro de estado invalido" 400 $r.Status

# 51. Total de cartera = suma de saldos de los activos, y el total no cambia con el filtro de estado
$sumaActivos = [decimal]0
foreach ($c in @($cartera.creditos)) { $sumaActivos += [decimal]$c.saldoPendiente }
Assert-Verdadero "51a. totalCarteraPendiente = suma de saldos activos" (([decimal]$cartera.totalCarteraPendiente -eq $sumaActivos) -and ($sumaActivos -gt 0)) "(total $($cartera.totalCarteraPendiente), suma $sumaActivos)"
Assert-Verdadero "51b. El total es el mismo con estado=ALL y estado=PAGADO_TOTAL" (($totalConAll -eq $sumaActivos) -and ($totalConPagados -eq $sumaActivos)) "(ALL $totalConAll, PAGADO_TOTAL $totalConPagados, activos $sumaActivos)"

# 52. Orden: del mas antiguo al mas reciente
$fechas = @($listaTodos | ForEach-Object { [datetime]$_.fechaCredito })
$ordenado = $true
for ($i = 1; $i -lt $fechas.Count; $i++) { if ($fechas[$i] -lt $fechas[$i - 1]) { $ordenado = $false } }
Assert-Verdadero "52. La cartera viene del mas antiguo al mas reciente" ($ordenado -and ($fechas.Count -ge 2)) "(creditos: $($fechas.Count))"

# 53. Filtro por cliente: solo creditos de ese cliente, total = saldo activo del cliente
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos?clienteId=$clienteVentaId" -Token $tokenA
$delCliente = @($r.Body.datos.creditos)
$sumaCliente = [decimal]0
foreach ($c in $delCliente) { $sumaCliente += [decimal]$c.saldoPendiente }
Assert-Verdadero "53a. clienteId trae solo ese cliente e incluye su fiado" ([bool]($delCliente | Where-Object { $_.id -eq $creditoAuto.id }) -and (@($delCliente | Where-Object { $_.clienteId -ne $clienteVentaId }).Count -eq 0))
Assert-Verdadero "53b. El total con clienteId es el saldo de ese cliente" ([decimal]$r.Body.datos.totalCarteraPendiente -eq $sumaCliente) "(total $($r.Body.datos.totalCarteraPendiente), suma $sumaCliente)"
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos?clienteId=$clienteVentaId" -Token $tokenB
Assert-Verdadero "53c. B filtra por el cliente de A: lista vacia y total 0" (($r.Status -eq 200) -and (@($r.Body.datos.creditos).Count -eq 0) -and ([decimal]$r.Body.datos.totalCarteraPendiente -eq 0))

# 54. Editar cliente
$r = Invoke-Api -Method Put -Url "$BaseUrl/api/creditos/clientes/$clienteVentaId" -Token $tokenA -BodyObj @{ nombre = "Cliente Editado $sufijo"; telefono = "3111111111" }
Assert-Status "54a. A edita su cliente" 200 $r.Status
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos/clientes" -Token $tokenA
$editado = $r.Body.datos | Where-Object { $_.id -eq $clienteVentaId }
Assert-Verdadero "54b. El cambio se ve en el listado" (($editado.nombre -eq "Cliente Editado $sufijo") -and ($editado.telefono -eq "3111111111"))
$r = Invoke-Api -Method Put -Url "$BaseUrl/api/creditos/clientes/$clienteVentaId" -Token $tokenB -BodyObj @{ nombre = "Hackeado" }
Assert-Status "54c. B edita el cliente de A" 404 $r.Status
$r = Invoke-Api -Method Put -Url "$BaseUrl/api/creditos/clientes/$clienteVentaId" -Token $tokenA -BodyObj @{ nombre = "" }
Assert-Status "54d. Editar cliente con nombre vacio" 400 $r.Status

# =====================================================================
# Bloque d: dashboard. Usuarios nuevos con datos conocidos: cada cifra se
# compara contra el valor EXACTO esperado, no solo el 200.
# =====================================================================
$emailDashA = "smoketestDashA_$sufijo@agrosig.test"
$emailDashB = "smoketestDashB_$sufijo@agrosig.test"
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/registro" -BodyObj @{ nombre = "Smoke Dash A"; email = $emailDashA; contrasena = $clave }
Assert-Status "60a. Registrar usuario dashboard A" 201 $r.Status
$tokenDashA = $r.Body.datos.token
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/auth/registro" -BodyObj @{ nombre = "Smoke Dash B"; email = $emailDashB; contrasena = $clave }
Assert-Status "60b. Registrar usuario dashboard B" 201 $r.Status
$tokenDashB = $r.Body.datos.token

# P1 normal, P2 queda en stock bajo, P3 sin stock con minimo (alerta), P4 sin stock con minimo 0 (sin alerta)
$productosDash = @{}
foreach ($p in @(
    @{ clave = "P1"; nombre = "Dash Concentrado $sufijo"; precioCompra = 80000; precioVenta = 95000; stockActual = 10; stockMinimo = 2 },
    @{ clave = "P2"; nombre = "Dash Vacuna $sufijo"; precioCompra = 10000; precioVenta = 14500; stockActual = 3; stockMinimo = 5 },
    @{ clave = "P3"; nombre = "Dash Bebedero $sufijo"; precioCompra = 20000; precioVenta = 30000; stockActual = 0; stockMinimo = 1 },
    @{ clave = "P4"; nombre = "Dash Comedero $sufijo"; precioCompra = 15000; precioVenta = 25000; stockActual = 0; stockMinimo = 0 }
)) {
    $r = Invoke-Api -Method Post -Url "$BaseUrl/api/inventario/productos" -Token $tokenDashA -BodyObj @{
        nombre = $p.nombre; precioCompra = $p.precioCompra; precioVenta = $p.precioVenta
        stockActual = $p.stockActual; stockMinimo = $p.stockMinimo; unidadMedida = "unidad"
    }
    Assert-Status "60c. Dash A crea producto $($p.clave)" 201 $r.Status
    $productosDash[$p.clave] = $r.Body.datos.id
}
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/clientes" -Token $tokenDashA -BodyObj @{ nombre = "Cliente Dash $sufijo" }
Assert-Status "60d. Dash A crea cliente" 201 $r.Status
$clienteDashId = $r.Body.datos.id

# Ventas en orden: V1 contado 2xP1, V2 contado 1xP2, V3 1xP1 (se anula), V5 fiado 1xP2 a 30 dias, V4 fiado 1xP1 a 2 dias
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenDashA -BodyObj @{ tipoPago = "CONTADO"; items = @(@{ productoId = $productosDash["P1"]; cantidad = 2 }) }
Assert-Status "60e. V1 contado 2xP1" 201 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenDashA -BodyObj @{ tipoPago = "CONTADO"; items = @(@{ productoId = $productosDash["P2"]; cantidad = 1 }) }
Assert-Status "60f. V2 contado 1xP2" 201 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenDashA -BodyObj @{ tipoPago = "CONTADO"; items = @(@{ productoId = $productosDash["P1"]; cantidad = 1 }) }
Assert-Status "60g. V3 contado 1xP1" 201 $r.Status
$r = Invoke-Api -Method Patch -Url "$BaseUrl/api/ventas/$($r.Body.datos.id)/anular" -Token $tokenDashA
Assert-Status "60h. V3 anulada" 200 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenDashA -BodyObj @{ tipoPago = "CREDITO"; clienteId = $clienteDashId; diasParaPagar = 30; items = @(@{ productoId = $productosDash["P2"]; cantidad = 1 }) }
Assert-Status "60i. V5 fiado 1xP2 a 30 dias" 201 $r.Status
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/ventas" -Token $tokenDashA -BodyObj @{ tipoPago = "CREDITO"; clienteId = $clienteDashId; diasParaPagar = 2; items = @(@{ productoId = $productosDash["P1"]; cantidad = 1 }) }
Assert-Status "60j. V4 fiado 1xP1 a 2 dias" 201 $r.Status
$ventaV4Id = $r.Body.datos.id

# Compra 2xP1 a 82.000 sin proveedor (despues de las ventas: no cambia su costo historico)
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/compras" -Token $tokenDashA -BodyObj @{ items = @(@{ productoId = $productosDash["P1"]; cantidad = 2; precioUnitario = 82000 }) }
Assert-Status "60k. Compra 2xP1 a 82.000" 201 $r.Status

# Abono de 30.000 al fiado de V4
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/creditos" -Token $tokenDashA
$creditoV4 = $r.Body.datos.creditos | Where-Object { $_.ventaId -eq $ventaV4Id }
$r = Invoke-Api -Method Post -Url "$BaseUrl/api/creditos/$($creditoV4.id)/pagos" -Token $tokenDashA -BodyObj @{ monto = 30000 }
Assert-Status "60l. Abono 30.000 al fiado de V4" 201 $r.Status

# 61. Resumen de A: cifras exactas
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/dashboard/resumen" -Token $tokenDashA
Assert-Status "61. GET /api/dashboard/resumen de A" 200 $r.Status
$d = $r.Body.datos
# ventas activas de hoy: 190.000 + 14.500 + 14.500 + 95.000 (V3 anulada no cuenta)
Assert-Verdadero "61a. ventasHoy = 314.000" ([decimal]$d.ventasHoy -eq 314000) "(obtuvo: $($d.ventasHoy))"
Assert-Verdadero "61b. ventasMes = 314.000" ([decimal]$d.ventasMes -eq 314000) "(obtuvo: $($d.ventasMes))"
# (95.000-80.000)x2 + (14.500-10.000) + (14.500-10.000) + (95.000-80.000)
Assert-Verdadero "61c. gananciaEstimadaMes = 54.000" ([decimal]$d.gananciaEstimadaMes -eq 54000) "(obtuvo: $($d.gananciaEstimadaMes))"
Assert-Verdadero "61d. ventasExcluidasDeGanancia = 0" ($d.ventasExcluidasDeGanancia -eq 0) "(obtuvo: $($d.ventasExcluidasDeGanancia))"
Assert-Verdadero "61e. productosSinStock = 2 (P3 y P4)" ($d.productosSinStock -eq 2) "(obtuvo: $($d.productosSinStock))"
Assert-Verdadero "61f. productosStockBajo = 1 (P2)" ($d.productosStockBajo -eq 1) "(obtuvo: $($d.productosStockBajo))"
# fiado V5 14.500 + fiado V4 (95.000 - 30.000)
Assert-Verdadero "61g. totalCarteraPendiente = 79.500" ([decimal]$d.totalCarteraPendiente -eq 79500) "(obtuvo: $($d.totalCarteraPendiente))"
# P2 + P3 (P4 tiene minimo 0) + fiado V4 que vence en 2 dias (V5 vence en 30)
Assert-Verdadero "61h. alertasActivas = 3" ($d.alertasActivas -eq 3) "(obtuvo: $($d.alertasActivas))"

$movs = @($d.ultimosMovimientos)
$esperados = @(
    @{ tipo = "ABONO"; monto = 30000; descripcion = "Abono de Cliente Dash $sufijo" },
    @{ tipo = "COMPRA"; monto = 164000; descripcion = "Compra" },
    @{ tipo = "VENTA"; monto = 95000; descripcion = "Venta fiada a Cliente Dash $sufijo" },
    @{ tipo = "VENTA"; monto = 14500; descripcion = "Venta fiada a Cliente Dash $sufijo" },
    @{ tipo = "VENTA"; monto = 14500; descripcion = "Venta de contado" }
)
$movsOk = $movs.Count -eq 5
for ($i = 0; $movsOk -and $i -lt 5; $i++) {
    $movsOk = ($movs[$i].tipo -eq $esperados[$i].tipo) -and ([decimal]$movs[$i].monto -eq $esperados[$i].monto) -and ($movs[$i].descripcion -eq $esperados[$i].descripcion)
}
$detalleMovs = ($movs | ForEach-Object { "$($_.tipo) $($_.monto) '$($_.descripcion)'" }) -join "; "
Assert-Verdadero "61i. ultimosMovimientos: abono, compra, V4, V5, V2 en ese orden (sin V1 ni la anulada)" $movsOk "(obtuvo: $detalleMovs)"

$serie = @($d.ventasUltimos7Dias)
$hoyStr = (Get-Date).ToString("yyyy-MM-dd")
$serieOk = $serie.Count -eq 7
for ($i = 0; $serieOk -and $i -lt 7; $i++) {
    $fechaEsperada = (Get-Date).Date.AddDays($i - 6).ToString("yyyy-MM-dd")
    $totalEsperado = if ($i -eq 6) { 314000 } else { 0 }
    $serieOk = ($serie[$i].fecha -eq $fechaEsperada) -and ([decimal]$serie[$i].total -eq $totalEsperado)
}
$detalleSerie = ($serie | ForEach-Object { "$($_.fecha)=$($_.total)" }) -join ", "
Assert-Verdadero "61j. ventasUltimos7Dias: 7 dias consecutivos hasta hoy ($hoyStr), hoy 314.000 y el resto 0" $serieOk "(obtuvo: $detalleSerie)"

# 62. B no ve nada de A: todo en cero
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/dashboard/resumen" -Token $tokenDashB
Assert-Status "62. GET resumen de B" 200 $r.Status
$b = $r.Body.datos
$bEnCero = ([decimal]$b.ventasHoy -eq 0) -and ([decimal]$b.ventasMes -eq 0) -and ([decimal]$b.gananciaEstimadaMes -eq 0) `
    -and ($b.ventasExcluidasDeGanancia -eq 0) -and ($b.productosSinStock -eq 0) -and ($b.productosStockBajo -eq 0) `
    -and ([decimal]$b.totalCarteraPendiente -eq 0) -and ($b.alertasActivas -eq 0) -and (@($b.ultimosMovimientos).Count -eq 0) `
    -and (@($b.ventasUltimos7Dias).Count -eq 7) -and (@($b.ventasUltimos7Dias | Where-Object { [decimal]$_.total -ne 0 }).Count -eq 0)
Assert-Verdadero "62a. El resumen de B esta en cero (no ve datos de A)" $bEnCero "(obtuvo: $($b | ConvertTo-Json -Depth 5 -Compress))"

# 63. Sin token
$r = Invoke-Api -Method Get -Url "$BaseUrl/api/dashboard/resumen"
Assert-Status "63. GET resumen sin token" 401 $r.Status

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
