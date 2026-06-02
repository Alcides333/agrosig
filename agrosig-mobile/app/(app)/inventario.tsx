import React, { useEffect, useState } from 'react';
import { View, Text, StyleSheet, FlatList, TouchableOpacity } from 'react-native';
import { router } from 'expo-router';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { productosService } from '../../src/features/productos/services/productosService';
import { Producto } from '../../src/features/productos/types/producto.types';
import { AppCard } from '../../src/components/ui/AppCard';
import { CurrencyText } from '../../src/components/ui/CurrencyText';
import { Colors, Typography, Spacing, Radius } from '../../src/constants/theme';

export default function InventarioScreen() {
  const [productos, setProductos] = useState<Producto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    productosService.listar()
      .then(setProductos)
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  return (
    <>
      <View style={styles.header}>
        <TouchableOpacity onPress={() => router.back()}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Inventario</Text>
      </View>

      <View style={styles.container}>
        {loading ? (
          <View style={styles.centered}>
            <Text style={styles.secondaryText}>Cargando productos...</Text>
          </View>
        ) : productos.length === 0 ? (
          <View style={styles.centered}>
            <MaterialCommunityIcons name="package-variant-closed" size={48} color={Colors.textSecondary} />
            <Text style={styles.secondaryText}>No hay productos registrados</Text>
          </View>
        ) : (
          <FlatList
            data={productos}
            keyExtractor={(item) => item.id.toString()}
            contentContainerStyle={styles.list}
            renderItem={({ item }) => (
              <AppCard style={styles.card}>
                <View style={styles.cardRow}>
                  <View style={styles.cardIcon}>
                    <MaterialCommunityIcons name="package-variant" size={22} color={Colors.primary} />
                  </View>
                  <View style={{ flex: 1 }}>
                    <Text style={styles.productName}>{item.nombre}</Text>
                    {item.unidadMedida ? (
                      <Text style={styles.unit}>{item.unidadMedida}</Text>
                    ) : null}
                  </View>
                  <View style={[styles.stockBadge, item.stockBajo && styles.stockBadgeLow]}>
                    <Text style={[styles.stockText, item.stockBajo && styles.stockTextLow]}>
                      {item.stockActual} uds
                    </Text>
                  </View>
                </View>
                <View style={styles.priceRow}>
                  <View>
                    <Text style={styles.priceLabel}>Compra</Text>
                    <CurrencyText amount={item.precioCompra} style={styles.priceValue} />
                  </View>
                  <View>
                    <Text style={styles.priceLabel}>Venta</Text>
                    <CurrencyText amount={item.precioVenta} style={[styles.priceValue, { color: Colors.primary }]} />
                  </View>
                  {item.stockBajo && (
                    <View style={styles.lowStockWarning}>
                      <MaterialCommunityIcons name="alert" size={14} color={Colors.danger} />
                      <Text style={styles.lowStockText}>Stock bajo</Text>
                    </View>
                  )}
                </View>
              </AppCard>
            )}
          />
        )}
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row', alignItems: 'center',
    paddingTop: 52, paddingBottom: Spacing.md, paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark },
  container: { flex: 1, backgroundColor: Colors.background },
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: Spacing.md },
  secondaryText: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary },
  list: { padding: Spacing.md, gap: Spacing.sm, paddingBottom: Spacing.xxl },
  card: { gap: Spacing.sm },
  cardRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.sm },
  cardIcon: {
    width: 40, height: 40, borderRadius: Radius.md,
    backgroundColor: Colors.surface, alignItems: 'center', justifyContent: 'center',
  },
  productName: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  unit: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary },
  stockBadge: {
    backgroundColor: '#DCFCE7', borderRadius: Radius.full, paddingHorizontal: 8, paddingVertical: 3,
  },
  stockBadgeLow: { backgroundColor: Colors.dangerLight },
  stockText: { fontSize: Typography.fontSizeXS, fontWeight: Typography.fontWeightSemibold, color: Colors.success },
  stockTextLow: { color: Colors.danger },
  priceRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 },
  priceLabel: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary },
  priceValue: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  lowStockWarning: { flexDirection: 'row', alignItems: 'center', gap: 2 },
  lowStockText: { fontSize: Typography.fontSizeXS, color: Colors.danger },
});
