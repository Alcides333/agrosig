import React from 'react';
import { View, StyleSheet, ViewStyle } from 'react-native';
import { Colors, Radius, Shadow, Spacing } from '../../constants/theme';

interface AppCardProps {
  children: React.ReactNode;
  style?: ViewStyle;
  dark?: boolean;
}

export const AppCard: React.FC<AppCardProps> = ({ children, style, dark }) => (
  <View style={[
    styles.card,
    dark && { backgroundColor: Colors.surfaceDark },
    style,
  ]}>
    {children}
  </View>
);

const styles = StyleSheet.create({
  card: {
    backgroundColor: Colors.background,
    borderRadius: Radius.lg,
    padding: Spacing.md,
    ...Shadow.card,
  },
});
