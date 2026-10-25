import React, { useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, ScrollView, TouchableOpacity,
} from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { LineChart } from 'react-native-gifted-charts';
import { AppCard } from '../../../src/components/ui/AppCard';
import { AppButton } from '../../../src/components/ui/AppButton';
import { CurrencyText } from '../../../src/components/ui/CurrencyText';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

const lineData = [
  { value: 80 }, { value: 95 }, { value: 70 }, { value: 110 },
  { value: 90 }, { value: 115 }, { value: 100 }, { value: 130 },
  { value: 120 }, { value: 145 }, { value: 135 }, { value: 160 },
];

export default function ReportesScreen() {
  const insets = useSafeAreaInsets();
  const [periodo] = useState('Este mes - Abril 2025');

  return (
    <>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Reportes</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={[styles.content, { paddingBottom: Spacing.xxl + insets.bottom }]}>

        {/* Selector de periodo */}
        <TouchableOpacity style={styles.periodoSelector}>
          <MaterialCommunityIcons name="calendar-outline" size={18} color={Colors.accent} />
          <Text style={styles.periodoText}>{periodo}</Text>
          <MaterialCommunityIcons name="chevron-down" size={18} color={Colors.textSecondary} />
        </TouchableOpacity>

        {/* Ventas totales */}
        <AppCard style={styles.ventasCard}>
          <View style={styles.ventasRow}>
            <View style={styles.ventasIconWrapper}>
              <MaterialCommunityIcons name="trending-up" size={18} color={Colors.success} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.cardLabel}>Ventas totales</Text>
              <CurrencyText amount={2340000} style={styles.cardValueLarge} />
            </View>
            <View style={styles.badge}>
              <Text style={styles.badgeText}>+12%</Text>
            </View>
          </View>
        </AppCard>

        {/* Compras y Ganancia */}
        <View style={styles.row}>
          <AppCard style={[styles.halfCard, { backgroundColor: Colors.dangerLight }]}>
            <View style={[styles.iconSmall, { backgroundColor: '#FCA5A5' }]}>
              <MaterialCommunityIcons name="trending-down" size={16} color={Colors.danger} />
            </View>
            <Text style={styles.cardLabelSm}>Compras</Text>
            <CurrencyText amount={1120000} style={styles.cardValueMd} />
          </AppCard>

          <AppCard style={[styles.halfCard, { backgroundColor: Colors.accentLight }]}>
            <View style={[styles.iconSmall, { backgroundColor: '#F6DFA0' }]}>
              <MaterialCommunityIcons name="currency-usd" size={16} color={Colors.primary} />
            </View>
            <Text style={styles.cardLabelSm}>Ganancia neta</Text>
            <CurrencyText amount={1220000} style={[styles.cardValueMd, { color: Colors.primary }]} />
          </AppCard>
        </View>

        {/* Grafico tendencia */}
        <AppCard>
          <View style={styles.chartHeader}>
            <Text style={styles.chartTitle}>Tendencia de ventas</Text>
            <Text style={styles.chartPeriodo}>Abril 2025</Text>
          </View>
          <LineChart
            data={lineData}
            color={Colors.chartLine}
            thickness={2}
            dataPointsColor={Colors.primary}
            dataPointsRadius={4}
            startFillColor={Colors.primaryLight}
            endFillColor="transparent"
            areaChart
            hideRules
            hideYAxisText
            height={140}
            curved
          />
        </AppCard>

        {/* Acciones */}
        <AppButton
          title="Descargar PDF"
          onPress={() => {}}
          style={{ marginTop: Spacing.md }}
        />
        <AppButton
          title="Compartir"
          onPress={() => {}}
          variant="outline"
          style={{ marginTop: Spacing.sm }}
        />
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
  content: { padding: Spacing.md, paddingBottom: Spacing.xxl, gap: Spacing.md },
  periodoSelector: {
    flexDirection: 'row', alignItems: 'center', gap: Spacing.sm,
    backgroundColor: Colors.background, borderRadius: Radius.lg,
    paddingHorizontal: Spacing.md, height: 52,
    borderWidth: 1, borderColor: Colors.border,
  },
  periodoText: { flex: 1, fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  ventasCard: {},
  ventasRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.md },
  ventasIconWrapper: {
    width: 36, height: 36, borderRadius: Radius.full,
    backgroundColor: '#DCFCE7', alignItems: 'center', justifyContent: 'center',
  },
  cardLabel: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  cardValueLarge: { fontSize: Typography.fontSizeXL, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary },
  badge: { backgroundColor: '#DCFCE7', borderRadius: Radius.full, paddingHorizontal: 8, paddingVertical: 3 },
  badgeText: { fontSize: Typography.fontSizeXS, color: Colors.success, fontWeight: Typography.fontWeightSemibold },
  row: { flexDirection: 'row', gap: Spacing.md },
  halfCard: { flex: 1 },
  iconSmall: {
    width: 32, height: 32, borderRadius: Radius.full,
    alignItems: 'center', justifyContent: 'center', marginBottom: 6,
  },
  cardLabelSm: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  cardValueMd: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightBold, color: Colors.textPrimary },
  chartHeader: { flexDirection: 'row', justifyContent: 'space-between', marginBottom: Spacing.md },
  chartTitle: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  chartPeriodo: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
});
