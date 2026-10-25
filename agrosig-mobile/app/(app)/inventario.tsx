import React, { useCallback, useEffect, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, FlatList, TouchableOpacity, RefreshControl, ActivityIndicator, Alert,
} from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { productosService } from '../../src/features/productos/services/productosService';
import { categoriasService } from '../../src/features/categorias/services/categoriasService';
import { Producto, EstadoStock } from '../../src/features/productos/types/producto.types';
import { Categoria } from '../../src/features/categorias/types/categoria.types';
import { AppCard } from '../../src/components/ui/AppCard';
import { AppInput } from '../../src/components/ui/AppInput';
import { CurrencyText } from '../../src/components/ui/CurrencyText';
import { Colors, Typography, Spacing, Radius } from '../../src/constants/theme';

const ESTADO_INFO: Record<EstadoStock, { texto: string; color: string; fondo: string }> = {
  NORMAL: { texto: 'Normal', color: Colors.success, fondo: '#DCFCE7' },
  STOCK_BAJO: { texto: 'Stock bajo', color: Colors.warning, fondo: '#FEF3C7' },
  SIN_STOCK: { texto: 'Sin stock', color: Colors.danger, fondo: Colors.dangerLight },
};

export default function InventarioScreen() {
  const insets = useSafeAreaInsets();
  const [productos, setProductos] = useState<Producto[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [busqueda, setBusqueda] = useState('');
  const [categoriaFiltro, setCategoriaFiltro] = useState<Categoria | null>(null);
  const [mostrarFiltro, setMostrarFiltro] = useState(false);
  const [loading, setLoading] = useState(true);
  const [refrescando, setRefrescando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async (mostrarCargando = true) => {
    if (mostrarCargando) setLoading(true);
    setError(null);
    try {
      const [listaProductos, listaCategorias] = await Promise.all([
        productosService.listar({
          search: busqueda.trim().length >= 2 ? busqueda.trim() : undefined,
          categoriaId: categoriaFiltro?.id,
        }),
        categoriasService.listar(),
      ]);
      setProductos(listaProductos);
      setCategorias(listaCategorias);
    } catch {
      setError('No hay conexión. Revisa tu señal e inténtalo de nuevo.');
    } finally {
      setLoading(false);
      setRefrescando(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busqueda, categoriaFiltro]);

  useEffect(() => {
    const temporizador = setTimeout(() => cargar(), 350);
    return () => clearTimeout(temporizador);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busqueda, categoriaFiltro]);

  useFocusEffect(
    useCallback(() => {
      cargar(false);
      // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [])
  );

  const handleDesactivar = (producto: Producto) => {
    Alert.alert(
      'Desactivar producto',
      `¿Seguro que deseas desactivar "${producto.nombre}"? Ya no aparecerá en tu inventario.`,
      [
        { text: 'Cancelar', style: 'cancel' },
        {
          text: 'Desactivar',
          style: 'destructive',
          onPress: async () => {
            try {
              await productosService.eliminar(producto.id);
              cargar(false);
            } catch {
              Alert.alert('Error', 'No se pudo desactivar el producto. Intenta de nuevo.');
            }
          },
        },
      ]
    );
  };

  return (
    <>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Inventario</Text>
        <TouchableOpacity onPress={() => router.push('/(app)/categorias')}>
          <MaterialCommunityIcons name="shape-outline" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
      </View>

      <View style={styles.container}>
        <View style={styles.filtros}>
          <AppInput
            iconName="magnify"
            placeholder="Buscar producto..."
            value={busqueda}
            onChangeText={setBusqueda}
            containerStyle={styles.buscador}
          />
          <TouchableOpacity
            style={styles.filtroCategoria}
            onPress={() => setMostrarFiltro(!mostrarFiltro)}
          >
            <Text style={styles.filtroCategoriaTexto} numberOfLines={1}>
              {categoriaFiltro?.nombre ?? 'Todas las categorías'}
            </Text>
            <MaterialCommunityIcons name="chevron-down" size={18} color={Colors.textSecondary} />
          </TouchableOpacity>
          {mostrarFiltro && (
            <AppCard style={styles.dropdownList}>
              <TouchableOpacity
                style={styles.dropdownItem}
                onPress={() => { setCategoriaFiltro(null); setMostrarFiltro(false); }}
              >
                <Text style={styles.dropdownItemText}>Todas las categorías</Text>
              </TouchableOpacity>
              {categorias.map((c) => (
                <TouchableOpacity
                  key={c.id}
                  style={styles.dropdownItem}
                  onPress={() => { setCategoriaFiltro(c); setMostrarFiltro(false); }}
                >
                  <Text style={styles.dropdownItemText}>{c.nombre}</Text>
                </TouchableOpacity>
              ))}
            </AppCard>
          )}
        </View>

        <TouchableOpacity
          style={styles.botonAgregar}
          onPress={() => router.push('/(app)/producto/formulario')}
        >
          <MaterialCommunityIcons name="plus" size={22} color={Colors.textOnDark} />
          <Text style={styles.botonAgregarTexto}>Agregar producto</Text>
        </TouchableOpacity>

        {loading ? (
          <View style={styles.centered}>
            <ActivityIndicator size="large" color={Colors.primary} />
            <Text style={styles.secondaryText}>Cargando productos...</Text>
          </View>
        ) : error ? (
          <View style={styles.centered}>
            <MaterialCommunityIcons name="wifi-off" size={48} color={Colors.textSecondary} />
            <Text style={styles.secondaryText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={() => cargar()}>
              <Text style={styles.retryText}>Reintentar</Text>
            </TouchableOpacity>
          </View>
        ) : productos.length === 0 ? (
          <View style={styles.centered}>
            <MaterialCommunityIcons name="package-variant-closed" size={48} color={Colors.textSecondary} />
            <Text style={styles.secondaryText}>Aún no tienes productos. Agrega el primero</Text>
          </View>
        ) : (
          <FlatList
            data={productos}
            keyExtractor={(item) => item.id.toString()}
            contentContainerStyle={[styles.list, { paddingBottom: Spacing.xxl + insets.bottom }]}
            refreshControl={
              <RefreshControl refreshing={refrescando} onRefresh={() => { setRefrescando(true); cargar(false); }} />
            }
            renderItem={({ item }) => {
              const estado = ESTADO_INFO[item.estado];
              return (
                <AppCard style={styles.card}>
                  <TouchableOpacity
                    onPress={() => router.push(`/(app)/producto/formulario?id=${item.id}`)}
                  >
                    <View style={styles.cardRow}>
                      <View style={styles.cardIcon}>
                        <MaterialCommunityIcons name="package-variant" size={22} color={Colors.primary} />
                      </View>
                      <View style={{ flex: 1 }}>
                        <Text style={styles.productName}>{item.nombre}</Text>
                        <Text style={styles.unit}>
                          {item.categoriaNombre ?? 'Sin categoría'}
                          {item.unidadMedida ? ` · ${item.unidadMedida}` : ''}
                        </Text>
                      </View>
                      <View style={[styles.stockBadge, { backgroundColor: estado.fondo }]}>
                        <Text style={[styles.stockText, { color: estado.color }]}>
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
                      {item.estado !== 'NORMAL' && (
                        <View style={styles.lowStockWarning}>
                          <MaterialCommunityIcons name="alert" size={14} color={estado.color} />
                          <Text style={[styles.lowStockText, { color: estado.color }]}>{estado.texto}</Text>
                        </View>
                      )}
                    </View>
                  </TouchableOpacity>
                  <TouchableOpacity style={styles.desactivarBtn} onPress={() => handleDesactivar(item)}>
                    <MaterialCommunityIcons name="close-circle-outline" size={18} color={Colors.danger} />
                    <Text style={styles.desactivarTexto}>Desactivar</Text>
                  </TouchableOpacity>
                </AppCard>
              );
            }}
          />
        )}
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  header: {
    backgroundColor: Colors.primary, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between',
    paddingBottom: Spacing.md, paddingHorizontal: Spacing.md, gap: Spacing.md,
  },
  headerTitle: { fontSize: Typography.fontSizeLG, fontWeight: Typography.fontWeightSemibold, color: Colors.textOnDark, flex: 1 },
  container: { flex: 1, backgroundColor: Colors.background },
  filtros: { paddingHorizontal: Spacing.md, paddingTop: Spacing.md, gap: Spacing.sm },
  buscador: { marginBottom: 0 },
  filtroCategoria: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
    backgroundColor: Colors.surface, borderRadius: Radius.md, paddingHorizontal: Spacing.md, height: 44,
  },
  filtroCategoriaTexto: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary, flex: 1 },
  dropdownList: { marginTop: -4 },
  dropdownItem: { paddingVertical: Spacing.sm, borderBottomWidth: 1, borderBottomColor: Colors.border },
  dropdownItemText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary },
  botonAgregar: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: Spacing.xs,
    backgroundColor: Colors.primary, marginHorizontal: Spacing.md, marginTop: Spacing.sm,
    height: 48, borderRadius: Radius.md,
  },
  botonAgregarTexto: { color: Colors.textOnDark, fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold },
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: Spacing.md, paddingHorizontal: Spacing.xl },
  secondaryText: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary, textAlign: 'center' },
  retryBtn: { backgroundColor: Colors.surface, paddingHorizontal: Spacing.lg, paddingVertical: Spacing.sm, borderRadius: Radius.md },
  retryText: { color: Colors.primary, fontWeight: Typography.fontWeightSemibold },
  list: { padding: Spacing.md, gap: Spacing.sm, paddingBottom: Spacing.xxl },
  card: { gap: Spacing.sm },
  cardRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.sm },
  cardIcon: {
    width: 40, height: 40, borderRadius: Radius.md,
    backgroundColor: Colors.surface, alignItems: 'center', justifyContent: 'center',
  },
  productName: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  unit: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary },
  stockBadge: { borderRadius: Radius.full, paddingHorizontal: 8, paddingVertical: 3 },
  stockText: { fontSize: Typography.fontSizeXS, fontWeight: Typography.fontWeightSemibold },
  priceRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 },
  priceLabel: { fontSize: Typography.fontSizeXS, color: Colors.textSecondary },
  priceValue: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  lowStockWarning: { flexDirection: 'row', alignItems: 'center', gap: 2 },
  lowStockText: { fontSize: Typography.fontSizeXS },
  desactivarBtn: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 6,
    marginTop: Spacing.sm, paddingTop: Spacing.sm, height: 44,
    borderTopWidth: 1, borderTopColor: Colors.border,
  },
  desactivarTexto: { color: Colors.danger, fontSize: Typography.fontSizeSM, fontWeight: Typography.fontWeightMedium },
});
