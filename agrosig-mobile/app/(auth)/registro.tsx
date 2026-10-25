import React, { useState } from 'react';
import {
  View, Text, StyleSheet, Alert, KeyboardAvoidingView,
  Platform, TouchableOpacity, ScrollView,
} from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppInput } from '../../src/components/ui/AppInput';
import { AppButton } from '../../src/components/ui/AppButton';
import { authService } from '../../src/features/auth/services/authService';
import { useAuthStore } from '../../src/features/auth/store/authStore';
import { Colors, Typography, Spacing, Radius } from '../../src/constants/theme';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

interface Errores {
  nombre?: string;
  email?: string;
  contrasena?: string;
  confirmar?: string;
}

export default function RegistroScreen() {
  const insets = useSafeAreaInsets();
  const [nombre, setNombre] = useState('');
  const [email, setEmail] = useState('');
  const [nombreNegocio, setNombreNegocio] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [confirmar, setConfirmar] = useState('');
  const [errores, setErrores] = useState<Errores>({});
  const [loading, setLoading] = useState(false);
  const { login } = useAuthStore();

  const validar = (): boolean => {
    const nuevosErrores: Errores = {};
    if (!nombre.trim()) {
      nuevosErrores.nombre = 'El nombre es obligatorio.';
    }
    if (!email.trim()) {
      nuevosErrores.email = 'El correo es obligatorio.';
    } else if (!EMAIL_REGEX.test(email.trim())) {
      nuevosErrores.email = 'Ingresa un correo válido, ej. nombre@dominio.com.';
    }
    if (!contrasena) {
      nuevosErrores.contrasena = 'La contraseña es obligatoria.';
    } else if (contrasena.length < 8) {
      nuevosErrores.contrasena = 'Debe tener al menos 8 caracteres.';
    }
    if (confirmar !== contrasena) {
      nuevosErrores.confirmar = 'Las contraseñas no coinciden.';
    }
    setErrores(nuevosErrores);
    return Object.keys(nuevosErrores).length === 0;
  };

  const handleRegistro = async () => {
    if (loading) return;
    if (!validar()) return;
    try {
      setLoading(true);
      const user = await authService.registrar({
        nombre: nombre.trim(),
        email: email.trim(),
        contrasena,
        nombreNegocio: nombreNegocio.trim() || undefined,
      });
      await login(user);
      router.replace('/(app)/dashboard');
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      const mensaje = axiosError?.response?.data?.mensaje;
      if (mensaje && mensaje.toLowerCase().includes('correo')) {
        setErrores((prev) => ({ ...prev, email: mensaje }));
      } else {
        Alert.alert('Error al registrarte', mensaje || 'No pudimos crear tu cuenta. Intenta de nuevo.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
    >
      <ScrollView contentContainerStyle={[styles.scroll, { paddingTop: Spacing.xxl + insets.top, paddingBottom: Spacing.xxl + insets.bottom }]} keyboardShouldPersistTaps="handled">
        <View style={styles.logoContainer}>
          <View style={styles.logoCircle}>
            <MaterialCommunityIcons name="account-plus-outline" size={40} color={Colors.accent} />
          </View>
          <Text style={styles.appName}>Crear cuenta</Text>
          <Text style={styles.subtitle}>Gestiona tu negocio con AgroSIG</Text>
        </View>

        <View style={styles.form}>
          <AppInput
            iconName="account-outline"
            placeholder="Nombre completo"
            value={nombre}
            onChangeText={setNombre}
            error={errores.nombre}
          />
          <AppInput
            iconName="email-outline"
            placeholder="Correo electrónico"
            value={email}
            onChangeText={setEmail}
            keyboardType="email-address"
            error={errores.email}
          />
          <AppInput
            iconName="storefront-outline"
            placeholder="Nombre de tu negocio (opcional)"
            value={nombreNegocio}
            onChangeText={setNombreNegocio}
          />
          <AppInput
            iconName="lock-outline"
            placeholder="Contraseña (mínimo 8 caracteres)"
            value={contrasena}
            onChangeText={setContrasena}
            isPassword
            error={errores.contrasena}
          />
          <AppInput
            iconName="lock-check-outline"
            placeholder="Confirmar contraseña"
            value={confirmar}
            onChangeText={setConfirmar}
            isPassword
            error={errores.confirmar}
          />
          <AppButton
            title="Registrarme"
            onPress={handleRegistro}
            loading={loading}
            style={styles.button}
          />
          <TouchableOpacity
            style={styles.loginLink}
            onPress={() => router.back()}
          >
            <Text style={styles.loginText}>
              ¿Ya tienes cuenta? <Text style={styles.loginTextBold}>Inicia sesión</Text>
            </Text>
          </TouchableOpacity>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: Colors.background,
  },
  scroll: {
    flexGrow: 1,
    justifyContent: 'center',
    paddingHorizontal: Spacing.xl,
    paddingVertical: Spacing.xxl,
  },
  logoContainer: {
    alignItems: 'center',
    marginBottom: Spacing.xl,
  },
  logoCircle: {
    width: 80,
    height: 80,
    borderRadius: Radius.full,
    backgroundColor: Colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: Spacing.md,
  },
  appName: {
    fontSize: Typography.fontSizeXXL,
    fontWeight: Typography.fontWeightBold,
    color: Colors.primary,
    marginBottom: Spacing.xs,
  },
  subtitle: {
    fontSize: Typography.fontSizeMD,
    color: Colors.textSecondary,
  },
  form: {
    gap: Spacing.md,
  },
  button: {
    marginTop: Spacing.sm,
  },
  loginLink: {
    alignItems: 'center',
    marginTop: Spacing.md,
  },
  loginText: {
    fontSize: Typography.fontSizeMD,
    color: Colors.textSecondary,
  },
  loginTextBold: {
    color: Colors.primary,
    fontWeight: Typography.fontWeightSemibold,
  },
});
