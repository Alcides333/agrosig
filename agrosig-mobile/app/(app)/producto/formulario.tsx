import React, { useEffect, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, ScrollView, TouchableOpacity, Alert,
  KeyboardAvoidingView, Platform, ActivityIndicator,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppInput } from '../../../src/components/ui/AppInput';
import { AppCard } from '../../../src/components/ui/AppCard';
import { productosService } from '../../../src/features/productos/services/productosService';
import { categoriasService } from '../../../src/features/categorias/services/categoriasService';
import { Categoria } from '../../../src/features/categorias/types/categoria.types';
import { formatearMiles, parsearMiles } from '../../../src/lib/currency';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

const UNIDADES = ['bulto', 'kg', 'unidad', 'litro', 'saco', 'frasco'];

interface Errores {
  nombre?: string;
  precioVenta?: string;
  stockActual?: string;
}

export default function FormularioProductoScreen() {
  const insets = useSafeAreaInsets();
  const { id } = useLocalSearchParams<{ id?: string }>();
  const editando = !!id;

  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [unidadMedida, setUnidadMedida] = useState('bulto');
  const [precioCompra, setPrecioCompra] = useState(0);
  const [precioVenta, setPrecioVenta] = useState(0);
  const [stockActual, setStockActual] = useState(0);
  const [stockMinimo, setStockMinimo] = useState(5);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [categoriaSeleccionada, setCategoriaSeleccionada] = useState<Categoria | null>(null);
  const [mostrarCategorias, setMostrarCategorias] = useState(false);
  const [mostrarUnidades, setMostrarUnidades] = useState(false);
  const [errores, setErrores] = useState<Errores>({});
  const [cargandoDatos, setCargandoDatos] = useState(editando);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    categoriasService.listar().then(setCategorias).catch(() => {});
  }, []);

  useEffect(() => {
    if (!editando) return;
    productosService.obtenerPorId(Number(id))
      .then((p) => {
        setNombre(p.nombre);
        setDescripcion(p.descripcion ?? '');
        setUnidadMedida(p.unidadMedida ?? 'bulto');
        setPrecioCompra(p.precioCompra);
        setPrecioVenta(p.precioVenta);
        setStockActual(p.stockActual);
        setStockMinimo(p.stockMinimo);
        if (p.categoriaId) {
          setCategoriaSeleccionada({ id: p.categoriaId, nombre: p.categoriaNombre ?? '', descripcion: null, activa: true });
        }
      })
      .catch(() => {
        Alert.alert('Error', 'No pudimos cargar el producto.', [{ text: 'OK', onPress: () => router.back() }]);
      })
      .finally(() => setCargandoDatos(false));
  }, [editando, id]);

  const validar = (): boolean => {
    const nuevosErrores: Errores = {};
    if (!nombre.trim()) {
      nuevosErrores.nombre = 'El nombre es obligatorio.';
    }
    if (!precioVenta || precioVenta <= 0) {
      nuevosErrores.precioVenta = 'El precio de venta debe ser mayor a 0.';
    }
    if (!editando && stockActual < 0) {
      nuevosErrores.stockActual = 'El stock no puede ser negativo.';
    }
    setErrores(nuevosErrores);
    return Object.keys(nuevosErrores).length === 0;
  };

  const handleGuardar = async () => {
    if (guardando) return;
    if (!validar()) return;
    const payload = {
      nombre: nombre.trim(),
      descripcion: descripcion.trim() || undefined,
      precioCompra,
      precioVenta,
      stockActual,
      stockMinimo,
      unidadMedida,
      categoriaId: categoriaSeleccionada?.id ?? null,
    };
    try {
      setGuardando(true);
      if (editando) {
        await productosService.actualizar(Number(id), payload);
      } else {
        await productosService.crear(payload);
      }
      Alert.alert(
        editando ? 'Producto actualizado' : 'Producto creado',
        editando ? 'Los cambios se guardaron correctamente.' : 'El producto se agregó a tu inventario.',
        [{ text: 'OK', onPress: () => router.back() }]
      );
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      const mensaje = axiosError?.response?.data?.mensaje;
      if (mensaje && mensaje.toLowerCase().includes('nombre')) {
        setErrores((prev) => ({ ...prev, nombre: mensaje }));
      } else {
        Alert.alert('Error', mensaje || 'No hay conexión. Revisa tu señal e inténtalo de nuevo.');
      }
    } finally {
      setGuardando(false);
    }
  };

  if (cargandoDatos) {
    return (
      <View style={styles.centered}>
        <ActivityIndicator size="large" color={Colors.primary} />
      </View>
    );
  }

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backBtn}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>{editando ? 'Editar producto' : 'Nuevo producto'}</Text>
      </View>

      <ScrollView style={styles.container} contentContainerStyle={[styles.content, { paddingBottom: Spacing.xxl + insets.bottom }]} keyboardShouldPersistTaps="handled">
        <Text style={styles.label}>Nombre</Text>
        <AppInput
          iconName="package-variant"
          placeholder="Ej. Concentrado Purina Pollo"
          value={nombre}
          onChangeText={setNombre}
          error={errores.nombre}
        />

        <Text style={styles.label}>Categoría <Text style={styles.opcional}>(opcional)</Text></Text>
        <TouchableOpacity style={styles.dropdown} onPress={() => setMostrarCategorias(!mostrarCategorias)}>
          <Text style={[styles.dropdownText, !categoriaSeleccionada && { color: Colors.textSecondary }]}>
            {categoriaSeleccionada?.nombre ?? 'Sin categoría'}
          </Text>
          <MaterialCommunityIcons name="chevron-down" size={20} color={Colors.textSecondary} />
        </TouchableOpacity>
        {mostrarCategorias && (
          <AppCard style={styles.dropdownList}>
            <TouchableOpacity
              style={styles.dropdownItem}
              onPress={() => { setCategoriaSeleccionada(null); setMostrarCategorias(false); }}
            >
              <Text style={styles.dropdownItemText}>Sin categoría</Text>
            </TouchableOpacity>
            {categorias.map((c) => (
              <TouchableOpacity
                key={c.id}
                style={styles.dropdownItem}
                onPress={() => { setCategoriaSeleccionada(c); setMostrarCategorias(false); }}
              >
                <Text style={styles.dropdownItemText}>{c.nombre}</Text>
              </TouchableOpacity>
            ))}
            <TouchableOpacity
              style={styles.dropdownItem}
              onPress={() => { setMostrarCategorias(false); router.push('/(app)/categorias'); }}
            >
              <Text style={[styles.dropdownItemText, { color: Colors.primary }]}>+ Gestionar categorías</Text>
            </TouchableOpacity>
          </AppCard>
        )}

        <Text style={styles.label}>Unidad de medida</Text>
        <TouchableOpacity style={styles.dropdown} onPress={() => setMostrarUnidades(!mostrarUnidades)}>
          <Text style={styles.dropdownText}>{unidadMedida}</Text>
          <MaterialCommunityIcons name="chevron-down" size={20} color={Colors.textSecondary} />
        </TouchableOpacity>
        {mostrarUnidades && (
          <AppCard style={styles.dropdownList}>
            {UNIDADES.map((u) => (
              <TouchableOpacity
                key={u}
                style={styles.dropdownItem}
                onPress={() => { setUnidadMedida(u); setMostrarUnidades(false); }}
              >
                <Text style={styles.dropdownItemText}>{u}</Text>
              </TouchableOpacity>
            ))}
          </AppCard>
        )}

        <View style={styles.row}>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Precio de compra</Text>
            <AppInput
              iconName="cash-minus"
              placeholder="0"
              value={formatearMiles(precioCompra)}
              onChangeText={(t) => setPrecioCompra(parsearMiles(t))}
              keyboardType="numeric"
            />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Precio de venta</Text>
            <AppInput
              iconName="cash-plus"
              placeholder="0"
              value={formatearMiles(precioVenta)}
              onChangeText={(t) => setPrecioVenta(parsearMiles(t))}
              keyboardType="numeric"
              error={errores.precioVenta}
            />
          </View>
        </View>

        <View style={styles.row}>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Stock inicial</Text>
            {editando ? (
              <View style={styles.soloLectura}>
                <Text style={styles.soloLecturaTexto}>{stockActual} (solo por ventas/compras)</Text>
              </View>
            ) : (
              <AppInput
                iconName="counter"
                placeholder="0"
                value={stockActual ? String(stockActual) : ''}
                onChangeText={(t) => setStockActual(parsearMiles(t))}
                keyboardType="numeric"
                error={errores.stockActual}
              />
            )}
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.label}>Stock mínimo</Text>
            <AppInput
              iconName="alert-outline"
              placeholder="5"
              value={stockMinimo ? String(stockMinimo) : ''}
              onChangeText={(t) => setStockMinimo(parsearMiles(t))}
              keyboardType="numeric"
            />
          </View>
        </View>

        <AppButton
          title={editando ? 'Guardar cambios' : 'Agregar producto'}
          onPress={handleGuardar}
          loading={guardando}
          style={styles.btnGuardar}
        />
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', backgroundColor: Colors.background },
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
  row: { flexDirection: 'row', gap: Spacing.md },
  dropdown: {
    flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center',
    backgroundColor: Colors.surface, borderRadius: Radius.md,
    paddingHorizontal: Spacing.md, height: 52,
  },
  dropdownText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary, textTransform: 'capitalize' },
  dropdownList: { marginTop: -4, maxHeight: 260 },
  dropdownItem: { paddingVertical: Spacing.sm, borderBottomWidth: 1, borderBottomColor: Colors.border },
  dropdownItemText: { fontSize: Typography.fontSizeMD, color: Colors.textPrimary, textTransform: 'capitalize' },
  soloLectura: { backgroundColor: Colors.surface, borderRadius: Radius.md, paddingHorizontal: Spacing.md, height: 52, justifyContent: 'center' },
  soloLecturaTexto: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary },
  btnGuardar: { marginTop: Spacing.lg },
});
