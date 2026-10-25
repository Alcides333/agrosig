import React, { useEffect, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, ScrollView, TouchableOpacity, Alert, TextInput,
} from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppCard } from '../../../src/components/ui/AppCard';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { productosService } from '../../../src/features/productos/services/productosService';
import { Producto } from '../../../src/features/productos/types/producto.types';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

export default function RegistrarCompraScreen() {
  const insets = useSafeAreaInsets();
  const [productos, setProductos] = useState<Producto[]>([]);
  const [productoSeleccionado, setProductoSeleccionado] = useState<Producto | null>(null);
  const [proveedor, setProveedor] = useState('');
  const [cantidad, setCantidad] = useState(1);
  const [costoUnitario, setCostoUnitario] = useState('');
  const [numeroFactura, setNumeroFactura] = useState('');
  const [showDropdown, setShowDropdown] = useState(false);
  const [loading, setLoading] = useState(false);

  const today = new Date().toLocaleDateString('es-CO', { day: '2-digit', month: '2-digit', year: 'numeric' });
  const costoTotal = (parseFloat(costoUnitario.replace(/\./g, '').replace(',', '.')) || 0) * cantidad;

  useEffect(() => {
    productosService.listar().then(setProductos).catch(console.error);
  }, []);

  const handleGuardar = () => {
    if (!proveedor.trim() || !productoSeleccionado || !costoUnitario) {
      Alert.alert('Campos requeridos', 'Completa proveedor, producto y costo unitario.');
      return;
    }
    setLoading(true);
    setTimeout(() => {
      setLoading(false);
      Alert.alert('Compra registrada!', 'La compra se guardo exitosamente.', [
        { text: 'OK', onPress: () => router.back() },
      ]);
    }, 500);
  };

  return (
    <>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Registrar Compra</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={[styles.content, { paddingBottom: Spacing.xxl + insets.bottom }]}>

        {/* Proveedor */}
        <Text style={styles.label}>Proveedor</Text>
        <View style={styles.inputRow}>
          <MaterialCommunityIcons name="account-outline" size={18} color={Colors.textSecondary} />
          <TextInput
            style={styles.textInput}
            placeholder="Nombre del proveedor"
            placeholderTextColor={Colors.textSecondary}
            value={proveedor}
            onChangeText={setProveedor}
          />
        </View>

        {/* Producto */}
        <Text style={styles.label}>Producto</Text>
        <TouchableOpacity style={styles.dropdown} onPress={() => setShowDropdown(!showDropdown)}>
          <MaterialCommunityIcons name="package-variant" size={18} color={Colors.textSecondary} />
          <Text style={[styles.dropdownText, !productoSeleccionado && { color: Colors.textSecondary }]}>
            {productoSeleccionado?.nombre ?? 'Selecciona un producto'}
          </Text>
          <MaterialCommunityIcons name="chevron-down" size={20} color={Colors.textSecondary} />
        </TouchableOpacity>
        {showDropdown && (
          <AppCard style={styles.dropdownList}>
            {productos.map((p) => (
              <TouchableOpacity key={p.id} style={styles.dropdownItem}
                onPress={() => { setProductoSeleccionado(p); setShowDropdown(false); }}>
                <Text style={styles.dropdownItemText}>{p.nombre}</Text>
              </TouchableOpacity>
            ))}
          </AppCard>
        )}

        {/* Cantidad y Costo */}
        <View style={styles.rowFields}>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Cantidad</Text>
            <View style={styles.cantidadRow}>
              <TouchableOpacity style={styles.cantidadBtn} onPress={() => setCantidad(Math.max(1, cantidad - 1))}>
                <Text style={styles.cantidadBtnText}>-</Text>
              </TouchableOpacity>
              <Text style={styles.cantidadValue}>{cantidad}</Text>
              <TouchableOpacity style={styles.cantidadBtn} onPress={() => setCantidad(cantidad + 1)}>
                <Text style={styles.cantidadBtnText}>+</Text>
              </TouchableOpacity>
            </View>
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Costo Unitario</Text>
            <View style={styles.inputRow}>
              <Text style={styles.currencyPrefix}>$</Text>
              <TextInput
                style={styles.textInput}
                placeholder="0"
                placeholderTextColor={Colors.textSecondary}
                keyboardType="numeric"
                value={costoUnitario}
                onChangeText={setCostoUnitario}
              />
            </View>
          </View>
        </View>

        {/* Total */}
        <AppCard dark style={styles.totalCard}>
          <Text style={styles.totalLabel}>Costo Total</Text>
          <CurrencyText amount={costoTotal} style={styles.totalValue} />
        </AppCard>

        {/* Fecha */}
        <Text style={styles.label}>Fecha de Compra</Text>
        <View style={styles.inputRow}>
          <MaterialCommunityIcons name="calendar-outline" size={18} color={Colors.textSecondary} />
          <Text style={[styles.textInput, { color: Colors.textPrimary, paddingVertical: 0, lineHeight: 20 }]}>{today}</Text>
        </View>

        {/* N Factura */}
        <Text style={styles.label}>
          N Factura <Text style={styles.opcional}>(opcional)</Text>
        </Text>
        <View style={styles.inputRow}>
          <MaterialCommunityIcons name="file-document-outline" size={18} color={Colors.textSecondary} />
          <TextInput
            style={styles.textInput}
            placeholder="Ej: FAC-001234"
            placeholderTextColor={Colors.textSecondary}
            value={numeroFactura}
            onChangeText={setNumeroFactura}
          />
        </View>

        <AppButton title="Guardar Compra" onPress={handleGuardar} loading={loading} style={{ marginTop: Spacing.lg }} />
      </ScrollView>
    </>
  );
}

const styles = StyleSheet.create({
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row', alignItems: 'center',
    paddingBottom: Spacing.md, paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark },
  container: { flex: 1, backgroundColor: Colors.background },
  content: { padding: Spacing.md, paddingBottom: Spacing.xxl, gap: Spacing.xs },
  label: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary, marginTop: Spacing.sm, marginBottom: 4 },
  opcional: { color: Colors.textSecondary, fontWeight: '400' },
  inputRow: {
    flexDirection: 'row', alignItems: 'center', gap: Spacing.sm,
    backgroundColor: Colors.surface, borderRadius: Radius.md, paddingHorizontal: Spacing.md, height: 52,
  },
  textInput: { flex: 1, fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  currencyPrefix: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary },
  dropdown: {
    flexDirection: 'row', alignItems: 'center', gap: Spacing.sm,
    backgroundColor: Colors.surface, borderRadius: Radius.md, paddingHorizontal: Spacing.md, height: 52,
  },
  dropdownText: { flex: 1, fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  dropdownList: { marginTop: 2 },
  dropdownItem: { paddingVertical: Spacing.sm, borderBottomWidth: 1, borderBottomColor: Colors.border },
  dropdownItemText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  rowFields: { flexDirection: 'row', gap: Spacing.md, alignItems: 'flex-start' },
  cantidadRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.md, backgroundColor: Colors.surface, borderRadius: Radius.md, height: 52, paddingHorizontal: Spacing.md },
  cantidadBtn: { padding: 4 },
  cantidadBtnText: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightBold, color: Colors.primary },
  cantidadValue: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary, minWidth: 24, textAlign: 'center' },
  totalCard: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: Spacing.sm },
  totalLabel: { fontSize: Typography.fontSizeMD, color: Colors.textOnDark },
  totalValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.accent },
});
