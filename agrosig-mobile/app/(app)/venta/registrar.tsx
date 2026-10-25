import React, { useEffect, useMemo, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, ScrollView, TouchableOpacity, Alert,
  KeyboardAvoidingView, Platform,
} from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppInput } from '../../../src/components/ui/AppInput';
import { AppCard } from '../../../src/components/ui/AppCard';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { productosService } from '../../../src/features/productos/services/productosService';
import { ventasService } from '../../../src/features/ventas/services/ventasService';
import { clientesService } from '../../../src/features/clientes/services/clientesService';
import { Producto } from '../../../src/features/productos/types/producto.types';
import { Cliente } from '../../../src/features/clientes/types/cliente.types';
import { parsearMiles } from '../../../src/lib/currency';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

interface ItemCarrito {
  producto: Producto;
  cantidad: number;
}

export default function RegistrarVentaScreen() {
  const insets = useSafeAreaInsets();
  const [productos, setProductos] = useState<Producto[]>([]);
  const [busqueda, setBusqueda] = useState('');
  const [mostrarResultados, setMostrarResultados] = useState(false);
  const [productoSeleccionado, setProductoSeleccionado] = useState<Producto | null>(null);
  const [cantidad, setCantidad] = useState(1);
  const [carrito, setCarrito] = useState<ItemCarrito[]>([]);

  const [tipoPago, setTipoPago] = useState<'CONTADO' | 'CREDITO'>('CONTADO');
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [clienteSeleccionado, setClienteSeleccionado] = useState<Cliente | null>(null);
  const [mostrarClientes, setMostrarClientes] = useState(false);
  const [mostrarNuevoCliente, setMostrarNuevoCliente] = useState(false);
  const [nuevoClienteNombre, setNuevoClienteNombre] = useState('');
  const [nuevoClienteTelefono, setNuevoClienteTelefono] = useState('');
  const [creandoCliente, setCreandoCliente] = useState(false);
  const [diasParaPagar, setDiasParaPagar] = useState(30);

  const [nombreClienteContado, setNombreClienteContado] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    productosService.listar().then(setProductos).catch(() => {});
    clientesService.listar().then(setClientes).catch(() => {});
  }, []);

  const resultadosBusqueda = useMemo(() => {
    if (!busqueda.trim()) return [];
    const texto = busqueda.trim().toLowerCase();
    return productos.filter((p) => p.nombre.toLowerCase().includes(texto)).slice(0, 8);
  }, [busqueda, productos]);

  const stockExcedido = !!productoSeleccionado && cantidad > productoSeleccionado.stockActual;

  const total = carrito.reduce((acc, i) => acc + i.producto.precioVenta * i.cantidad, 0);

  const agregarAlCarrito = () => {
    if (!productoSeleccionado || stockExcedido) return;
    setCarrito((prev) => {
      const existente = prev.find((i) => i.producto.id === productoSeleccionado.id);
      if (existente) {
        return prev.map((i) =>
          i.producto.id === productoSeleccionado.id ? { ...i, cantidad: i.cantidad + cantidad } : i
        );
      }
      return [...prev, { producto: productoSeleccionado, cantidad }];
    });
    setProductoSeleccionado(null);
    setCantidad(1);
    setBusqueda('');
  };

  const quitarDelCarrito = (productoId: number) => {
    setCarrito((prev) => prev.filter((i) => i.producto.id !== productoId));
  };

  const handleCrearCliente = async () => {
    if (!nuevoClienteNombre.trim()) {
      Alert.alert('Nombre requerido', 'Escribe el nombre del cliente.');
      return;
    }
    try {
      setCreandoCliente(true);
      const cliente = await clientesService.crear({
        nombre: nuevoClienteNombre.trim(),
        telefono: nuevoClienteTelefono.trim() || undefined,
      });
      setClientes((prev) => [...prev, cliente]);
      setClienteSeleccionado(cliente);
      setMostrarNuevoCliente(false);
      setNuevoClienteNombre('');
      setNuevoClienteTelefono('');
    } catch {
      Alert.alert('Error', 'No se pudo crear el cliente. Intenta de nuevo.');
    } finally {
      setCreandoCliente(false);
    }
  };

  const handleGuardar = async () => {
    if (loading) return;
    if (carrito.length === 0) {
      Alert.alert('Agrega productos', 'Debes agregar al menos un producto a la venta.');
      return;
    }
    if (tipoPago === 'CREDITO' && !clienteSeleccionado) {
      Alert.alert('Selecciona un cliente', 'Una venta fiada necesita un cliente.');
      return;
    }
    try {
      setLoading(true);
      await ventasService.registrar({
        nombreCliente: tipoPago === 'CREDITO' ? clienteSeleccionado!.nombre : (nombreClienteContado.trim() || undefined),
        clienteId: tipoPago === 'CREDITO' ? clienteSeleccionado!.id : undefined,
        diasParaPagar: tipoPago === 'CREDITO' ? diasParaPagar : undefined,
        tipoPago,
        items: carrito.map((i) => ({ productoId: i.producto.id, cantidad: i.cantidad })),
      });
      Alert.alert('¡Venta registrada!', 'La venta se guardó exitosamente.', [
        { text: 'OK', onPress: () => router.back() },
      ]);
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      const mensaje = axiosError?.response?.data?.mensaje || 'No hay conexión. Revisa tu señal e inténtalo de nuevo.';
      Alert.alert('Error', mensaje);
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backBtn}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Nueva venta</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={[styles.content, { paddingBottom: Spacing.xxl + insets.bottom }]} keyboardShouldPersistTaps="handled">

        <Text style={styles.label}>Buscar producto</Text>
        <AppInput
          iconName="magnify"
          placeholder="Escribe el nombre del producto..."
          value={busqueda}
          onChangeText={(t) => { setBusqueda(t); setMostrarResultados(true); }}
        />
        {mostrarResultados && resultadosBusqueda.length > 0 && (
          <AppCard style={styles.dropdownList}>
            {resultadosBusqueda.map((p) => (
              <TouchableOpacity
                key={p.id}
                style={styles.dropdownItem}
                onPress={() => {
                  setProductoSeleccionado(p);
                  setCantidad(1);
                  setMostrarResultados(false);
                }}
              >
                <Text style={styles.dropdownItemText}>{p.nombre}</Text>
                <Text style={styles.dropdownItemStock}>Stock: {p.stockActual}</Text>
              </TouchableOpacity>
            ))}
          </AppCard>
        )}

        {productoSeleccionado && (
          <AppCard style={styles.seleccionCard}>
            <Text style={styles.productoNombre}>{productoSeleccionado.nombre}</Text>
            <CurrencyText amount={productoSeleccionado.precioVenta} style={styles.precioUnitario} />
            <View style={styles.cantidadRow}>
              <TouchableOpacity style={styles.cantidadBtn} onPress={() => setCantidad(Math.max(1, cantidad - 1))}>
                <MaterialCommunityIcons name="minus" size={20} color={Colors.primary} />
              </TouchableOpacity>
              <Text style={styles.cantidadValue}>{cantidad}</Text>
              <TouchableOpacity style={styles.cantidadBtn} onPress={() => setCantidad(cantidad + 1)}>
                <MaterialCommunityIcons name="plus" size={20} color={Colors.primary} />
              </TouchableOpacity>
            </View>
            {stockExcedido && (
              <Text style={styles.stockWarning}>
                Solo hay {productoSeleccionado.stockActual} disponibles. Reduce la cantidad.
              </Text>
            )}
            <AppButton
              title="Agregar a la venta"
              onPress={agregarAlCarrito}
              disabled={stockExcedido}
              style={{ marginTop: Spacing.sm }}
            />
          </AppCard>
        )}

        {carrito.length > 0 && (
          <>
            <Text style={styles.label}>Productos en la venta</Text>
            {carrito.map((i) => (
              <AppCard key={i.producto.id} style={styles.itemCarrito}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.itemNombre}>{i.producto.nombre}</Text>
                  <Text style={styles.itemDetalle}>{i.cantidad} × <CurrencyText amount={i.producto.precioVenta} /></Text>
                </View>
                <CurrencyText amount={i.producto.precioVenta * i.cantidad} style={styles.itemSubtotal} />
                <TouchableOpacity onPress={() => quitarDelCarrito(i.producto.id)} style={styles.quitarBtn}>
                  <MaterialCommunityIcons name="close" size={18} color={Colors.danger} />
                </TouchableOpacity>
              </AppCard>
            ))}
          </>
        )}

        <AppCard dark style={styles.totalCard}>
          <Text style={styles.totalLabel}>Total</Text>
          <CurrencyText amount={total} style={styles.totalValue} />
        </AppCard>

        <Text style={styles.label}>Forma de pago</Text>
        <View style={styles.segmentado}>
          <TouchableOpacity
            style={[styles.segmentoBtn, tipoPago === 'CONTADO' && styles.segmentoBtnActivo]}
            onPress={() => setTipoPago('CONTADO')}
          >
            <Text style={[styles.segmentoTexto, tipoPago === 'CONTADO' && styles.segmentoTextoActivo]}>Contado</Text>
          </TouchableOpacity>
          <TouchableOpacity
            style={[styles.segmentoBtn, tipoPago === 'CREDITO' && styles.segmentoBtnActivo]}
            onPress={() => setTipoPago('CREDITO')}
          >
            <Text style={[styles.segmentoTexto, tipoPago === 'CREDITO' && styles.segmentoTextoActivo]}>Fiado</Text>
          </TouchableOpacity>
        </View>

        {tipoPago === 'CONTADO' ? (
          <>
            <Text style={styles.label}>Cliente <Text style={styles.opcional}>(opcional)</Text></Text>
            <AppInput
              iconName="account-outline"
              placeholder="Nombre del cliente"
              value={nombreClienteContado}
              onChangeText={setNombreClienteContado}
            />
          </>
        ) : (
          <>
            <Text style={styles.label}>Cliente</Text>
            <TouchableOpacity style={styles.dropdown} onPress={() => setMostrarClientes(!mostrarClientes)}>
              <Text style={[styles.dropdownText, !clienteSeleccionado && { color: Colors.textSecondary }]}>
                {clienteSeleccionado?.nombre ?? 'Selecciona un cliente'}
              </Text>
              <MaterialCommunityIcons name="chevron-down" size={20} color={Colors.textSecondary} />
            </TouchableOpacity>
            {mostrarClientes && (
              <AppCard style={styles.dropdownList}>
                {clientes.map((c) => (
                  <TouchableOpacity
                    key={c.id}
                    style={styles.dropdownItem}
                    onPress={() => { setClienteSeleccionado(c); setMostrarClientes(false); }}
                  >
                    <Text style={styles.dropdownItemText}>{c.nombre}</Text>
                  </TouchableOpacity>
                ))}
                <TouchableOpacity
                  style={styles.dropdownItem}
                  onPress={() => { setMostrarClientes(false); setMostrarNuevoCliente(true); }}
                >
                  <Text style={[styles.dropdownItemText, { color: Colors.primary }]}>+ Nuevo cliente</Text>
                </TouchableOpacity>
              </AppCard>
            )}

            {mostrarNuevoCliente && (
              <AppCard style={styles.nuevoClienteCard}>
                <AppInput
                  iconName="account-plus-outline"
                  placeholder="Nombre del cliente"
                  value={nuevoClienteNombre}
                  onChangeText={setNuevoClienteNombre}
                />
                <AppInput
                  iconName="phone-outline"
                  placeholder="Teléfono (opcional)"
                  value={nuevoClienteTelefono}
                  onChangeText={setNuevoClienteTelefono}
                  keyboardType="phone-pad"
                  containerStyle={{ marginTop: Spacing.sm }}
                />
                <AppButton
                  title="Guardar cliente"
                  onPress={handleCrearCliente}
                  loading={creandoCliente}
                  style={{ marginTop: Spacing.sm }}
                />
              </AppCard>
            )}

            <Text style={styles.label}>Días para pagar</Text>
            <AppInput
              iconName="calendar-clock-outline"
              placeholder="30"
              value={diasParaPagar ? String(diasParaPagar) : ''}
              onChangeText={(t) => setDiasParaPagar(parsearMiles(t) || 30)}
              keyboardType="numeric"
            />
            <Text style={styles.fechaLimiteTexto}>
              Fecha límite: {new Date(Date.now() + diasParaPagar * 86400000).toLocaleDateString('es-CO')}
            </Text>
          </>
        )}

        <AppButton
          title="Guardar venta"
          onPress={handleGuardar}
          loading={loading}
          style={styles.btnGuardar}
        />
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row',
    alignItems: 'center', paddingBottom: Spacing.md,
    paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  backBtn: { padding: 4 },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark },
  container: { flex: 1, backgroundColor: Colors.background },
  content: { padding: Spacing.md, paddingBottom: Spacing.xxl, gap: Spacing.sm },
  label: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary, marginTop: Spacing.sm },
  opcional: { color: Colors.textSecondary, fontWeight: '400' },
  dropdown: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
    backgroundColor: Colors.surface, borderRadius: Radius.md,
    paddingHorizontal: Spacing.md, height: 52,
  },
  dropdownText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  dropdownList: { marginTop: -4, maxHeight: 260 },
  dropdownItem: {
    paddingVertical: Spacing.sm, borderBottomWidth: 1, borderBottomColor: Colors.border,
    flexDirection: 'row', justifyContent: 'space-between',
  },
  dropdownItemText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  dropdownItemStock: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  seleccionCard: { gap: Spacing.xs, alignItems: 'center' },
  productoNombre: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  precioUnitario: { fontSize: Typography.fontSizeLG, color: Colors.primary, fontWeight: Typography.fontWeightSemibold },
  cantidadRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.lg, marginTop: Spacing.sm },
  cantidadBtn: {
    width: 48, height: 48, borderRadius: Radius.md, backgroundColor: Colors.surface,
    alignItems: 'center', justifyContent: 'center',
  },
  cantidadValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary, minWidth: 32, textAlign: 'center' },
  stockWarning: { color: Colors.danger, fontSize: Typography.fontSizeSM, marginTop: Spacing.xs, textAlign: 'center' },
  itemCarrito: { flexDirection: 'row', alignItems: 'center', gap: Spacing.sm },
  itemNombre: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  itemDetalle: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  itemSubtotal: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  quitarBtn: { padding: Spacing.xs },
  totalCard: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginVertical: Spacing.sm },
  totalLabel: { fontSize: Typography.fontSizeMD, color: Colors.textOnDark },
  totalValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.accent },
  segmentado: { flexDirection: 'row', backgroundColor: Colors.surface, borderRadius: Radius.md, padding: 4 },
  segmentoBtn: { flex: 1, height: 44, alignItems: 'center', justifyContent: 'center', borderRadius: Radius.sm },
  segmentoBtnActivo: { backgroundColor: Colors.primary },
  segmentoTexto: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  segmentoTextoActivo: { color: Colors.textOnDark },
  nuevoClienteCard: { gap: Spacing.xs },
  fechaLimiteTexto: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  btnGuardar: { marginTop: Spacing.lg },
});
