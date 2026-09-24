import React, { useState } from 'react';
import { View, Text, TextInput, StyleSheet, TouchableOpacity, ViewStyle, TextInputProps } from 'react-native';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Typography, Radius, Spacing } from '../../constants/theme';

interface AppInputProps extends TextInputProps {
  iconName: keyof typeof MaterialCommunityIcons.glyphMap;
  containerStyle?: ViewStyle;
  isPassword?: boolean;
  error?: string;
}

export const AppInput: React.FC<AppInputProps> = ({
  iconName, containerStyle, isPassword, error, ...rest
}) => {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <View style={containerStyle}>
      <View style={[styles.container, error ? styles.containerError : null]}>
        <MaterialCommunityIcons name={iconName} size={20} color={Colors.textSecondary} style={styles.icon} />
        <TextInput
          style={styles.input}
          placeholderTextColor={Colors.textSecondary}
          secureTextEntry={isPassword && !showPassword}
          autoCapitalize="none"
          {...rest}
        />
        {isPassword && (
          <TouchableOpacity onPress={() => setShowPassword(!showPassword)}>
            <MaterialCommunityIcons
              name={showPassword ? 'eye-off' : 'eye'}
              size={20}
              color={Colors.textSecondary}
            />
          </TouchableOpacity>
        )}
      </View>
      {error ? <Text style={styles.errorText}>{error}</Text> : null}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: Colors.surface,
    borderRadius: Radius.xl,
    paddingHorizontal: Spacing.md,
    height: 52,
    gap: Spacing.sm,
    borderWidth: 1.5,
    borderColor: 'transparent',
  },
  containerError: {
    borderColor: Colors.danger,
  },
  icon: { marginRight: 4 },
  input: {
    flex: 1,
    fontSize: Typography.fontSizeMD,
    color: Colors.textPrimary,
  },
  errorText: {
    color: Colors.danger,
    fontSize: Typography.fontSizeSM,
    marginTop: Spacing.xs,
    marginLeft: Spacing.md,
  },
});
