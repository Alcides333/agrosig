import React, { useState } from 'react';
import { View, TextInput, StyleSheet, TouchableOpacity, ViewStyle, TextInputProps } from 'react-native';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Typography, Radius, Spacing } from '../../constants/theme';

interface AppInputProps extends TextInputProps {
  iconName: keyof typeof MaterialCommunityIcons.glyphMap;
  containerStyle?: ViewStyle;
  isPassword?: boolean;
}

export const AppInput: React.FC<AppInputProps> = ({
  iconName, containerStyle, isPassword, ...rest
}) => {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <View style={[styles.container, containerStyle]}>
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
  },
  icon: { marginRight: 4 },
  input: {
    flex: 1,
    fontSize: Typography.fontSizeMD,
    color: Colors.textPrimary,
  },
});
