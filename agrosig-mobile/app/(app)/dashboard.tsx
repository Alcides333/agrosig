import React from 'react';
import {
  View, Text, StyleSheet, ScrollView,
  TouchableOpacity, StatusBar,
} from 'react-native';
import { router } from 'expo-router';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { BarChart } from 'react-native-gifted-charts';
import { SafeAreaView } from 'react-native-safe-area-context';
import { AppCard } from '../../src/components/ui/AppCard';
import { CurrencyText } from '../../src/components/ui/CurrencyText';
import { useAuthStore } from '../../src/features/auth/store/authStore';
import { Colors, Typography, Spacing, Radius, Shadow } from '../../src/constants/theme';

const barData = [
  { value: 80, label: 'Lun', frontColor: Colors.chartBar },
  { value: 110, label: 'Mar', frontColor: Colors.chartBar },
  { value: 95, label: 'Mie', frontColor: Colors.chartBar },
  { value: 145, label: 'Jue', frontColor: Colors.chartBarActive },
  { value: 70, label: 'Vie', frontColor: Colors.chartBar },
  { value: 55, label: 'Sab', frontColor: Colors.chartBar },
  { value: 60, label: 'Dom', frontColor: Colors.chartBar },
];

const acciones = [
  { label: 'Registrar\nVenta', icon: 'cart-outline', route: '/(app)/venta/registrar' },
  { label: 'Registrar\nCompra', icon: 'truck-delivery-outline', route: '/(app)/compra/registrar' },
  { label: 'Ver\nInventario', icon: 'clipboard-list-outline', route: '/(app)/inventario' },
  { label: 'Historial de\nVentas', icon: 'receipt', route: '/(app)/venta/historial' },
  { label: 'Reportes', icon: 'chart-bar', route: '/(app)/reportes' },
];

export default function DashboardScreen() {
  const { user, logout } = useAuthStore();
  const nombre = user?.nombre?.split(' ')[0] ?? 'Usuario';

  const hora = new Date().getHours();
  const saludo = hora < 12 ? 'Buenos dias' : hora < 18 ? 'Buenas tardes' : 'Buenas noches';

  const handleLogout = async () => {
    await logout();
    router.replace('/(auth)/login');
  };

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar barStyle="dark-content" backgroundColor={Colors.background} />
      <ScrollView showsVerticalScrollIndicator={false} contentContainerStyle={styles.scroll}>

        {/* Header */}
        <View style={styles.header}>
          <View>
            <Text style={styles.saludo}>{saludo},</Text>
            <Text style={styles.nombre}>{nombre}</Text>
          </View>
          <TouchableOpacity style={styles.notifBtn} onPress={handleLogout}>
            <MaterialCommunityIcons name="logout" size={24} color={Colors.textPrimary} />
          </TouchableOpacity>
        </View>

        {/* Cards resumen */}
        <View style={styles.cardsRow}>
          <AppCard dark style={styles.cardGanancias}>
            <MaterialCommunityIcons name="currency-usd" size={20} color={Colors.accent} />
            <Text style={styles.cardLabelDark}>Ganancias hoy</Text>
            <CurrencyText amount={145000} style={styles.cardValueDark} />
          </AppCard>

          <AppCard style={styles.cardStock}>
            <MaterialCommunityIcons name="package-variant" size={20} color={Colors.primary} />
            <Text style={styles.cardLabelLight}>{'Productos en\nstock'}</Text>
            <Text style={styles.cardValueLight}>23</Text>
          </AppCard>
        </View>

        {/* Grafico semanal */}
        <AppCard style={styles.chartCard}>
          <View style={styles.chartHeader}>
            <Text style={styles.chartTitle}>Ingresos Semanales</Text>
            <View style={styles.chipSemana}>
              <Text style={styles.chipText}>Esta semana</Text>
            </View>
          </View>
          <BarChart
            data={barData}
            barWidth={28}
            spacing={12}
            roundedTop
            hideRules
            hideYAxisText
            xAxisLabelTextStyle={{ color: Colors.textSecondary, fontSize: 11 }}
            noOfSections={4}
            maxValue={180}
            height={120}
          />
        </AppCard>

        {/* Acciones rapidas */}
        <Text style={styles.seccionTitulo}>Acciones Rapidas</Text>
        <View style={styles.accionesGrid}>
          {acciones.map((accion, i) => (
            <TouchableOpacity
              key={i}
              style={styles.accionBtn}
              onPress={() => router.push(accion.route as never)}
              activeOpacity={0.8}
            >
              <View style={styles.accionIconWrapper}>
                <MaterialCommunityIcons name={accion.icon as 'cart-outline'} size={28} color={Colors.textOnDark} />
              </View>
              <Text style={styles.accionLabel}>{accion.label}</Text>
            </TouchableOpacity>
          ))}
        </View>

      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  scroll: { padding: Spacing.md, paddingBottom: Spacing.xxl },
  header: {
    flexDirection: 'row', justifyContent: 'space-between',
    alignItems: 'flex-start', marginBottom: Spacing.lg,
  },
  saludo: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary },
  nombre: { fontSize: Typography.fontSizeXXL, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary },
  notifBtn: { padding: Spacing.xs },
  cardsRow: { flexDirection: 'row', gap: Spacing.md, marginBottom: Spacing.md },
  cardGanancias: { flex: 1, gap: 4 },
  cardStock: { flex: 1, gap: 4, alignItems: 'flex-start' },
  cardLabelDark: { fontSize: Typography.fontSizeSM, color: Colors.accent, marginTop: 4 },
  cardValueDark: { fontSize: Typography.fontSizeXXL, fontWeight: Typography.fontWeightBold, color: Colors.textOnDark },
  cardLabelLight: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary, marginTop: 4 },
  cardValueLight: { fontSize: Typography.fontSizeXXL, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary },
  chartCard: { marginBottom: Spacing.lg },
  chartHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginBottom: Spacing.md },
  chartTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  chipSemana: { backgroundColor: Colors.surface, borderRadius: Radius.full, paddingHorizontal: 10, paddingVertical: 3 },
  chipText: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary },
  seccionTitulo: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary, marginBottom: Spacing.md },
  accionesGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.md },
  accionBtn: {
    width: '47%', backgroundColor: Colors.background, borderRadius: Radius.lg,
    padding: Spacing.md, alignItems: 'center', gap: Spacing.sm, ...Shadow.card,
  },
  accionIconWrapper: {
    width: 52, height: 52, borderRadius: Radius.md,
    backgroundColor: Colors.primary, alignItems: 'center', justifyContent: 'center',
  },
  accionLabel: { fontSize: Typography.fontSizeSM, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary, textAlign: 'center' },
});
