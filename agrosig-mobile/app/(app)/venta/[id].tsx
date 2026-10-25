import React, { useCallback, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, ScrollView, TouchableOpacity, ActivityIndicator, Alert,
} from 'react-native';
import { router, useFocusEffect, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppCard } from '../../../src/components/ui/AppCard';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { ventasService } from '../../../src/features/ventas/services/ventasService';
import { VentaResponse } from '../../../src/features/ventas/types/venta.types';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

export default function DetalleVentaScreen() {
  const insets = useSafeAreaInsets();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [venta, setVenta] = useState<VentaResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [anulando, setAnulando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(() => {
    setLoading(true);
    setError(null);
    ventasService.obtenerPorId(Number(id))
      .then(setVenta)
      .catch(() => setError('No pudimos cargar la venta. Intenta de nuevo.'))
      .finally(() => setLoading(false));
  }, [id]);

  useFocusEffect(useCallback(() => { cargar(); }, [cargar]));

  const handleAnular = () => {
    Alert.alert(
      'Anular venta',
      '¿Seguro que deseas anular esta venta? El stock de los productos se devolverá al inventario. Esta acción no se puede deshacer.',
      [
        { text: 'Cancelar', style: 'cancel' },
        {
          text: 'Anular venta',
          style: 'destructive',
          onPress: async () => {
            try {
              setAnulando(true);
              const actualizada = await ventasService.anular(Number(id));
              setVenta(actualizada);
              Alert.alert('Venta anulada', 'El stock fue devuelto al inventario.');
            } catch (error: unknown) {
              const axiosError = error as { response?: { data?: { mensaje?: string } } };
              Alert.alert('No se pudo anular', axiosError?.response?.data?.mensaje || 'Intenta de nuevo.');
            } finally {
              setAnulando(false);
            }
          },
        },
      ]
    );
  };

  if (loading) {
    return (
      <View style={styles.centered}>
        <ActivityIndicator size="large" color={Colors.primary} />
      </View>
    );
  }

  if (error || !venta) {
    return (
      <View style={styles.centered}>
        <Text style={styles.secondaryText}>{error || 'Venta no encontrada.'}</Text>
        <TouchableOpacity style={styles.retryBtn} onPress={cargar}>
          <Text style={styles.retryText}>Reintentar</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backBtn}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Detalle de venta</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={[styles.content, { paddingBottom: Spacing.xxl + insets.bottom }]}>
        <AppCard style={styles.infoCard}>
          <Text style={styles.clienteTexto}>{venta.nombreCliente || 'Venta de contado'}</Text>
          <Text style={styles.fechaTexto}>
            {new Date(venta.fechaVenta).toLocaleString('es-CO', { dateStyle: 'long', timeStyle: 'short' })}
          </Text>
          <View style={styles.infoRow}>
            <View style={[styles.badge, venta.tipoPago === 'CREDITO' ? styles.badgeFiado : styles.badgeContado]}>
              <Text style={styles.badgeTexto}>{venta.tipoPago === 'CREDITO' ? 'Fiado' : 'Contado'}</Text>
            </View>
            {venta.estado === 'ANULADA' && (
              <View style={[styles.badge, styles.badgeAnulada]}>
                <Text style={[styles.badgeTexto, { color: Colors.textOnDark }]}>Anulada</Text>
              </View>
            )}
          </View>
        </AppCard>

        <Text style={styles.label}>Productos</Text>
        {venta.items.map((item) => (
          <AppCard key={item.productoId} style={styles.itemCard}>
            <View style={{ flex: 1 }}>
              <Text style={styles.itemNombre}>{item.nombreProducto}</Text>
              <Text style={styles.itemDetalle}>{item.cantidad} × <CurrencyText amount={item.precioUnitario} /></Text>
            </View>
            <CurrencyText amount={item.subtotal} style={styles.itemSubtotal} />
          </AppCard>
        ))}

        <AppCard dark style={styles.totalCard}>
          <Text style={styles.totalLabel}>Total</Text>
          <CurrencyText amount={venta.totalVenta} style={styles.totalValue} />
        </AppCard>

        {venta.estado === 'ACTIVA' && (
          <AppButton
            title="Anular venta"
            onPress={handleAnular}
            loading={anulando}
            variant="outline"
            style={styles.btnAnular}
          />
        )}
      </ScrollView>
    </>
  );
}

const styles = StyleSheet.create({
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: Spacing.md, backgroundColor: Colors.background, paddingHorizontal: Spacing.xl },
  secondaryText: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary, textAlign: 'center' },
  retryBtn: { backgroundColor: Colors.surface, paddingHorizontal: Spacing.lg, paddingVertical: Spacing.sm, borderRadius: Radius.md },
  retryText: { color: Colors.primary, fontWeight: Typography.fontWeightSemibold },
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row',
    alignItems: 'center', paddingBottom: Spacing.md,
    paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  backBtn: { padding: 4 },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark },
  container: { flex: 1, backgroundColor: Colors.background },
  content: { padding: Spacing.md, paddingBottom: Spacing.xxl, gap: Spacing.sm },
  infoCard: { gap: 4 },
  clienteTexto: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  fechaTexto: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  infoRow: { flexDirection: 'row', gap: Spacing.sm, marginTop: Spacing.xs },
  badge: { borderRadius: Radius.full, paddingHorizontal: 10, paddingVertical: 4 },
  badgeContado: { backgroundColor: '#DCFCE7' },
  badgeFiado: { backgroundColor: Colors.accentLight },
  badgeAnulada: { backgroundColor: Colors.danger },
  badgeTexto: { fontSize: Typography.fontSizeXS, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  label: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary, marginTop: Spacing.sm },
  itemCard: { flexDirection: 'row', alignItems: 'center' },
  itemNombre: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  itemDetalle: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  itemSubtotal: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  totalCard: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: Spacing.sm },
  totalLabel: { fontSize: Typography.fontSizeMD, color: Colors.textOnDark },
  totalValue: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.accent },
  btnAnular: { marginTop: Spacing.lg },
});
