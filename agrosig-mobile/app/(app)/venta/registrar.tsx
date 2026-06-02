import React, { useEffect, useState } from 'react';
import {
  View, Text, StyleSheet, ScrollView, TouchableOpacity, Alert,
} from 'react-native';
import { router } from 'expo-router';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppInput } from '../../../src/components/ui/AppInput';
import { AppCard } from '../../../src/components/ui/AppCard';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { productosService } from '../../../src/features/productos/services/productosService';
import { ventasService } from '../../../src/features/ventas/services/ventasService';
import { useAuthStore } from '../../../src/features/auth/store/authStore';
import { Producto } from '../../../src/features/productos/types/producto.types';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

export default function RegistrarVentaScreen() {
  const { user } = useAuthStore();
  const [productos, setProductos] = useState<Producto[]>([]);
  const [productoSeleccionado, setProductoSeleccionado] = useState<Producto | null>(null);
  const [cantidad, setCantidad] = useState(1);
  const [nombreCliente, setNombreCliente] = useState('');
  const [loading, setLoading] = useState(false);
  const [showDropdown, setShowDropdown] = useState(false);

  useEffect(() => {
    productosService.listar().then(setProductos).catch(console.error);
  }, []);

  const total = productoSeleccionado ? productoSeleccionado.precioVenta * cantidad : 0;

  const handleGuardar = async () => {
    if (!productoSeleccionado) {
      Alert.alert('Selecciona un producto', 'Debes seleccionar un producto para registrar la venta.');
      return;
    }
    try {
      setLoading(true);
      await ventasService.registrar({
        nombreCliente: nombreCliente || undefined,
        tipoPago: 'CONTADO',
        items: [{ productoId: productoSeleccionado.id, cantidad }],
      }, user!.id);
      Alert.alert('Venta registrada!', 'La venta se guardo exitosamente.', [
        { text: 'OK', onPress: () => router.back() },
      ]);
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      const mensaje = axiosError?.response?.data?.mensaje || 'No se pudo registrar la venta.';
      Alert.alert('Error', mensaje);
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      {/* Header */}
      <View style={styles.header}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backBtn}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Registrar Venta</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={styles.content}>

        {/* Selector de producto */}
        <Text style={styles.label}>Producto</Text>
        <TouchableOpacity
          style={styles.dropdown}
          onPress={() => setShowDropdown(!showDropdown)}
        >
          <Text style={[styles.dropdownText, !productoSeleccionado && { color: Colors.textSecondary }]}>
            {productoSeleccionado?.nombre ?? 'Selecciona un producto'}
          </Text>
          <MaterialCommunityIcons name="chevron-down" size={20} color={Colors.textSecondary} />
        </TouchableOpacity>

        {showDropdown && (
          <AppCard style={styles.dropdownList}>
            {productos.map((p) => (
              <TouchableOpacity
                key={p.id}
                style={styles.dropdownItem}
                onPress={() => { setProductoSeleccionado(p); setShowDropdown(false); }}
              >
                <Text style={styles.dropdownItemText}>{p.nombre}</Text>
                <Text style={styles.dropdownItemStock}>Stock: {p.stockActual}</Text>
              </TouchableOpacity>
            ))}
          </AppCard>
        )}

        {/* Cantidad */}
        <Text style={styles.label}>Cantidad</Text>
        <View style={styles.cantidadRow}>
          <TouchableOpacity
            style={styles.cantidadBtn}
            onPress={() => setCantidad(Math.max(1, cantidad - 1))}
          >
            <MaterialCommunityIcons name="minus" size={20} color={Colors.primary} />
          </TouchableOpacity>
          <Text style={styles.cantidadValue}>{cantidad}</Text>
          <TouchableOpacity
            style={styles.cantidadBtn}
            onPress={() => setCantidad(cantidad + 1)}
          >
            <MaterialCommunityIcons name="plus" size={20} color={Colors.primary} />
          </TouchableOpacity>
        </View>

        {/* Precio por unidad */}
        {productoSeleccionado && (
          <>
            <Text style={styles.label}>Precio por unidad</Text>
            <View style={styles.precioBox}>
              <CurrencyText amount={productoSeleccionado.precioVenta} style={styles.precioText} />
            </View>
          </>
        )}

        {/* Total */}
        <AppCard dark style={styles.totalCard}>
          <Text style={styles.totalLabel}>Total</Text>
          <CurrencyText amount={total} style={styles.totalValue} />
        </AppCard>

        {/* Cliente */}
        <Text style={styles.label}>
          Cliente <Text style={styles.opcional}>(opcional)</Text>
        </Text>
        <AppInput
          iconName="account-outline"
          placeholder="Nombre del cliente"
          value={nombreCliente}
          onChangeText={setNombreCliente}
        />

        <AppButton
          title="Guardar Venta"
          onPress={handleGuardar}
          loading={loading}
          style={styles.btnGuardar}
        />
      </ScrollView>
    </>
  );
}

const styles = StyleSheet.create({
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row',
    alignItems: 'center', paddingTop: 52, paddingBottom: Spacing.md,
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
  dropdownList: { marginTop: -4 },
  dropdownItem: {
    paddingVertical: Spacing.sm, borderBottomWidth: 1, borderBottomColor: Colors.border,
    flexDirection: 'row', justifyContent: 'space-between',
  },
  dropdownItemText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  dropdownItemStock: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  cantidadRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.lg },
  cantidadBtn: {
    width: 44, height: 44, borderRadius: Radius.md, backgroundColor: Colors.surface,
    alignItems: 'center', justifyContent: 'center',
  },
  cantidadValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary, minWidth: 32, textAlign: 'center' },
  precioBox: { backgroundColor: Colors.surface, borderRadius: Radius.md, paddingHorizontal: Spacing.md, height: 52, justifyContent: 'center' },
  precioText: { fontSize: Typography.fontSizeLG, color: Colors.textPrimary },
  totalCard: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginVertical: Spacing.sm },
  totalLabel: { fontSize: Typography.fontSizeMD, color: Colors.textOnDark },
  totalValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.accent },
  btnGuardar: { marginTop: Spacing.lg },
});
