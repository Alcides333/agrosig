import React, { useCallback, useEffect, useState } from 'react';
import {
  StatusBar, View, Text, StyleSheet, FlatList, TouchableOpacity, Alert,
  ActivityIndicator, KeyboardAvoidingView, Platform,
} from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppButton } from '../../../src/components/ui/AppButton';
import { AppInput } from '../../../src/components/ui/AppInput';
import { AppCard } from '../../../src/components/ui/AppCard';
import { categoriasService } from '../../../src/features/categorias/services/categoriasService';
import { Categoria } from '../../../src/features/categorias/types/categoria.types';
import { Colors, Typography, Spacing, Radius } from '../../../src/constants/theme';

export default function CategoriasScreen() {
  const insets = useSafeAreaInsets();
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [errorNombre, setErrorNombre] = useState<string | undefined>();
  const [editando, setEditando] = useState<Categoria | null>(null);
  const [guardando, setGuardando] = useState(false);

  const cargar = useCallback(() => {
    setLoading(true);
    setError(null);
    categoriasService.listar()
      .then(setCategorias)
      .catch(() => setError('No hay conexión. Revisa tu señal e inténtalo de nuevo.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { cargar(); }, [cargar]);

  const limpiarFormulario = () => {
    setNombre('');
    setDescripcion('');
    setErrorNombre(undefined);
    setEditando(null);
  };

  const handleEditar = (categoria: Categoria) => {
    setEditando(categoria);
    setNombre(categoria.nombre);
    setDescripcion(categoria.descripcion ?? '');
    setErrorNombre(undefined);
  };

  const handleGuardar = async () => {
    if (guardando) return;
    if (!nombre.trim()) {
      setErrorNombre('El nombre de la categoría es obligatorio.');
      return;
    }
    try {
      setGuardando(true);
      const payload = { nombre: nombre.trim(), descripcion: descripcion.trim() || undefined };
      if (editando) {
        await categoriasService.actualizar(editando.id, payload);
      } else {
        await categoriasService.crear(payload);
      }
      limpiarFormulario();
      cargar();
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      setErrorNombre(axiosError?.response?.data?.mensaje || 'No se pudo guardar la categoría.');
    } finally {
      setGuardando(false);
    }
  };

  const handleDesactivar = (categoria: Categoria) => {
    Alert.alert(
      'Desactivar categoría',
      `¿Seguro que deseas desactivar "${categoria.nombre}"?`,
      [
        { text: 'Cancelar', style: 'cancel' },
        {
          text: 'Desactivar',
          style: 'destructive',
          onPress: async () => {
            try {
              await categoriasService.eliminar(categoria.id);
              if (editando?.id === categoria.id) limpiarFormulario();
              cargar();
            } catch {
              Alert.alert('Error', 'No se pudo desactivar la categoría. Intenta de nuevo.');
            }
          },
        },
      ]
    );
  };

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>
      <StatusBar barStyle="light-content" />
      <View style={[styles.header, { paddingTop: insets.top + 28 }]}>
        <TouchableOpacity onPress={() => router.back()} style={styles.backBtn}>
          <MaterialCommunityIcons name="arrow-left" size={24} color={Colors.textOnDark} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>Categorías</Text>
      </View>

      <View style={styles.container}>
        <AppCard style={styles.formCard}>
          <Text style={styles.formTitle}>
            {editando ? `Editando "${editando.nombre}"` : 'Nueva categoría'}
          </Text>
          <AppInput
            iconName="shape-outline"
            placeholder="Ej. Concentrados"
            value={nombre}
            onChangeText={setNombre}
            error={errorNombre}
          />
          <AppInput
            iconName="text"
            placeholder="Descripción (opcional)"
            value={descripcion}
            onChangeText={setDescripcion}
            containerStyle={{ marginTop: Spacing.sm }}
          />
          <View style={styles.formBotones}>
            {editando && (
              <TouchableOpacity style={styles.cancelarBtn} onPress={limpiarFormulario}>
                <Text style={styles.cancelarTexto}>Cancelar</Text>
              </TouchableOpacity>
            )}
            <AppButton
              title={editando ? 'Guardar cambios' : 'Agregar'}
              onPress={handleGuardar}
              loading={guardando}
              style={{ flex: 1 }}
            />
          </View>
        </AppCard>

        {loading ? (
          <View style={styles.centered}>
            <ActivityIndicator size="large" color={Colors.primary} />
          </View>
        ) : error ? (
          <View style={styles.centered}>
            <Text style={styles.secondaryText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={cargar}>
              <Text style={styles.retryText}>Reintentar</Text>
            </TouchableOpacity>
          </View>
        ) : categorias.length === 0 ? (
          <View style={styles.centered}>
            <MaterialCommunityIcons name="shape-outline" size={48} color={Colors.textSecondary} />
            <Text style={styles.secondaryText}>Aún no tienes categorías. Agrega la primera</Text>
          </View>
        ) : (
          <FlatList
            data={categorias}
            keyExtractor={(item) => item.id.toString()}
            contentContainerStyle={[styles.list, { paddingBottom: Spacing.xxl + insets.bottom }]}
            renderItem={({ item }) => (
              <AppCard style={styles.card}>
                <TouchableOpacity style={{ flex: 1 }} onPress={() => handleEditar(item)}>
                  <Text style={styles.categoriaNombre}>{item.nombre}</Text>
                  {item.descripcion ? <Text style={styles.categoriaDesc}>{item.descripcion}</Text> : null}
                </TouchableOpacity>
                <TouchableOpacity onPress={() => handleDesactivar(item)} style={styles.trashBtn}>
                  <MaterialCommunityIcons name="trash-can-outline" size={22} color={Colors.danger} />
                </TouchableOpacity>
              </AppCard>
            )}
          />
        )}
      </View>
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
  formCard: { margin: Spacing.md, gap: Spacing.sm },
  formTitle: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightSemibold, color: Colors.textPrimary },
  formBotones: { flexDirection: 'row', gap: Spacing.sm, marginTop: Spacing.xs },
  cancelarBtn: { justifyContent: 'center', paddingHorizontal: Spacing.md },
  cancelarTexto: { color: Colors.textSecondary, fontWeight: Typography.fontWeightMedium },
  centered: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: Spacing.md, paddingHorizontal: Spacing.xl },
  secondaryText: { fontSize: Typography.fontSizeMD, color: Colors.textSecondary, textAlign: 'center' },
  retryBtn: { backgroundColor: Colors.surface, paddingHorizontal: Spacing.lg, paddingVertical: Spacing.sm, borderRadius: Radius.md },
  retryText: { color: Colors.primary, fontWeight: Typography.fontWeightSemibold },
  list: { paddingHorizontal: Spacing.md, gap: Spacing.sm, paddingBottom: Spacing.xxl },
  card: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  categoriaNombre: { fontSize: Typography.fontSizeMD, fontWeight: Typography.fontWeightMedium, color: Colors.textPrimary },
  categoriaDesc: { fontSize: Typography.fontSizeSM, color: Colors.textSecondary, marginTop: 2 },
  trashBtn: { padding: Spacing.sm },
});
