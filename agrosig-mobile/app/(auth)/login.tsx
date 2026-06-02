import React, { useState } from 'react';
import {
  View, Text, StyleSheet, Alert, KeyboardAvoidingView,
  Platform, TouchableOpacity,
} from 'react-native';
import { router } from 'expo-router';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { AppInput } from '../../src/components/ui/AppInput';
import { AppButton } from '../../src/components/ui/AppButton';
import { authService } from '../../src/features/auth/services/authService';
import { useAuthStore } from '../../src/features/auth/store/authStore';
import { Colors, Typography, Spacing, Radius } from '../../src/constants/theme';

export default function LoginScreen() {
  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [loading, setLoading] = useState(false);
  const { login } = useAuthStore();

  const handleLogin = async () => {
    if (!email.trim() || !contrasena.trim()) {
      Alert.alert('Campos requeridos', 'Por favor ingresa tu correo y contrasena.');
      return;
    }
    try {
      setLoading(true);
      const user = await authService.login({ email: email.trim(), contrasena });
      await login(user);
      router.replace('/(app)/dashboard');
    } catch (error: unknown) {
      const axiosError = error as { response?: { data?: { mensaje?: string } } };
      const mensaje = axiosError?.response?.data?.mensaje || 'Correo o contrasena incorrectos.';
      Alert.alert('Error al ingresar', mensaje);
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
    >
      {/* Logo */}
      <View style={styles.logoContainer}>
        <View style={styles.logoCircle}>
          <MaterialCommunityIcons name="leaf" size={40} color={Colors.accent} />
        </View>
        <Text style={styles.appName}>AgroSIG</Text>
        <Text style={styles.subtitle}>Gestion de Inventario Agricola</Text>
      </View>

      {/* Formulario */}
      <View style={styles.form}>
        <AppInput
          iconName="email-outline"
          placeholder="Correo electronico"
          value={email}
          onChangeText={setEmail}
          keyboardType="email-address"
          containerStyle={styles.input}
        />
        <AppInput
          iconName="lock-outline"
          placeholder="Contrasena"
          value={contrasena}
          onChangeText={setContrasena}
          isPassword
          containerStyle={styles.input}
        />
        <AppButton
          title="Ingresar"
          onPress={handleLogin}
          loading={loading}
          style={styles.button}
        />
        <TouchableOpacity style={styles.forgotPassword}>
          <Text style={styles.forgotText}>Olvide mi contrasena</Text>
        </TouchableOpacity>
      </View>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: Colors.background,
    justifyContent: 'center',
    paddingHorizontal: Spacing.xl,
  },
  logoContainer: {
    alignItems: 'center',
    marginBottom: Spacing.xxl,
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
  input: {
    marginBottom: 0,
  },
  button: {
    marginTop: Spacing.sm,
  },
  forgotPassword: {
    alignItems: 'center',
    marginTop: Spacing.sm,
  },
  forgotText: {
    fontSize: Typography.fontSizeMD,
    color: Colors.textSecondary,
  },
});
