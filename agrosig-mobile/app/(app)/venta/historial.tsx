import React, { useCallback, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, FlatList, TouchableOpacity, RefreshControl, ActivityIndicator,
} from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { ventasService } from '../../../src/features/ventas/services/ventasService';
import { VentaResponse, Periodo } from '../../../src/features/ventas/types/venta.types';
import { AppCard } from '../../../src/components/ui/AppCard';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

const FILTROS: { key: Periodo | 'todas'; label: string }[] = [
  { key: 'hoy', label: 'Hoy' },
  { key: 'semana', label: 'Semana' },
  { key: 'mes', label: 'Mes' },
  { key: 'todas', label: 'Todas' },
];

export default function HistorialVentasScreen() {
  const insets = useSafeAreaInsets();
  const [ventas, setVentas] = useState<VentaResponse[]>([]);
  const [filtro, setFiltro] = useState<Periodo | 'todas'>('hoy');
  const [loading, setLoading] = useState(true);
  const [refrescando, setRefrescando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback((periodo: Periodo | 'todas', mostrarCargando = true) => {
    if (mostrarCargando) setLoading(true);
    setError(null);
    ventasService.listar(periodo === 'todas' ? undefined : periodo)
      .then(setVentas)
      .catch(() => setError('No hay conexión. Revisa tu señal e inténtalo de nuevo.'))
      .finally(() => { setLoading(false); setRefrescando(false); });
  }, []);

  useFocusEffect(
    useCallback(() => {
      cargar(filtro, false);
      // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [filtro])
  );

  const cambiarFiltro = (key: Periodo | 'todas') => {
    setFiltro(key);
    cargar(key);
  };

  return (
    <>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Historial de ventas</Text>
      </View>

      <View style={styles.container}>
        <View style={styles.chips}>
          {FILTROS.map((f) => (
            <TouchableOpacity
              key={f.key}
              style={[styles.chip, filtro === f.key && styles.chipActivo]}
              onPress={() => cambiarFiltro(f.key)}
            >
              <Text style={[styles.chipTexto, filtro === f.key && styles.chipTextoActivo]}>{f.label}</Text>
            </TouchableOpacity>
          ))}
        </View>

        {loading ? (
          <View style={styles.centered}>
            <ActivityIndicator size="large" color={Colors.primary} />
          </View>
        ) : error ? (
          <View style={styles.centered}>
            <Text style={styles.secondaryText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={() => cargar(filtro)}>
              <Text style={styles.retryText}>Reintentar</Text>
            </TouchableOpacity>
          </View>
        ) : ventas.length === 0 ? (
          <View style={styles.centered}>
            <MaterialCommunityIcons name="receipt" size={48} color={Colors.textSecondary} />
            <Text style={styles.secondaryText}>No hay ventas en este período</Text>
          </View>
        ) : (
          <FlatList
            data={ventas}
            keyExtractor={(item) => item.id.toString()}
            contentContainerStyle={[styles.list, { paddingBottom: Spacing.xxl + insets.bottom }]}
            refreshControl={
              <RefreshControl refreshing={refrescando} onRefresh={() => { setRefrescando(true); cargar(filtro, false); }} />
            }
            renderItem={({ item }) => (
              <TouchableOpacity onPress={() => router.push(`/(app)/venta/${item.id}`)}>
                <AppCard style={[styles.card, item.estado === 'ANULADA' && styles.cardAnulada]}>
                  <View style={{ flex: 1 }}>
                    <Text style={styles.clienteTexto}>{item.nombreCliente || 'Venta de contado'}</Text>
                    <Text style={styles.fechaTexto}>
                      {new Date(item.fechaVenta).toLocaleString('es-CO', { dateStyle: 'short', timeStyle: 'short' })}
                    </Text>
                  </View>
                  <View style={{ alignItems: 'flex-end' }}>
                    <CurrencyText amount={item.totalVenta} style={styles.totalTexto} />
                    <View style={[styles.badge, item.tipoPago === 'CREDITO' ? styles.badgeFiado : styles.badgeContado]}>
                      <Text style={styles.badgeTexto}>{item.tipoPago === 'CREDITO' ? 'Fiado' : 'Contado'}</Text>
                    </View>
                    {item.estado === 'ANULADA' && <Text style={styles.anuladaTexto}>Anulada</Text>}
                  </View>
                </AppCard>
              </TouchableOpacity>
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
    paddingBottom: Spacing.md, paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark },
  container: { flex: 1, backgroundColor: Colors.background },
  chips: { flexDirection: 'row', gap: Spacing.sm, padding: Spacing.md },
  chip: { paddingHorizontal: Spacing.md, height: 40, borderRadius: Radius.full, backgroundColor: Colors.surface, alignItems: 'center', justifyContent: 'center' },
  chipActivo: { backgroundColor: Colors.primary },
  chipTexto: { fontSize: Typography.fontSizeSM, color: Colors.textPrimary, fontWeight: Typography.fontWeightMedium },
  chipTextoActivo: { color: Colors.textOnDark },
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: Spacing.md, paddingHorizontal: Spacing.xl },
  secondaryText: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary, textAlign: 'center' },
  retryBtn: { backgroundColor: Colors.surface, paddingHorizontal: Spacing.lg, paddingVertical: Spacing.sm, borderRadius: Radius.md },
  retryText: { color: Colors.primary, fontWeight: Typography.fontWeightSemibold },
  list: { padding: Spacing.md, gap: Spacing.sm, paddingBottom: Spacing.xxl },
  card: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  cardAnulada: { opacity: 0.6 },
  clienteTexto: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  fechaTexto: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary, marginTop: 2 },
  totalTexto: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  badge: { borderRadius: Radius.full, paddingHorizontal: 8, paddingVertical: 2, marginTop: 4 },
  badgeContado: { backgroundColor: '#DCFCE7' },
  badgeFiado: { backgroundColor: Colors.accentLight },
  badgeTexto: { fontSize: Typography.fontSizeXS, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  anuladaTexto: { fontSize: Typography.fontSizeXS, color: Colors.danger, fontWeight: Typography.fontWeightSemibold, marginTop: 2 },
});
