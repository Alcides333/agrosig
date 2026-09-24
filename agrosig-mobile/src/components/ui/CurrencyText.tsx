import React from 'react';
import { Text, TextStyle, StyleProp } from 'react-native';

interface CurrencyTextProps {
  amount: number;
  style?: StyleProp<TextStyle>;
}

// Formatea numero como pesos colombianos: 145000 -> $145.000
export const CurrencyText: React.FC<CurrencyTextProps> = ({ amount, style }) => {
  const formatted = new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    minimumFractionDigits: 0,
  }).format(amount);

  return <Text style={style}>{formatted}</Text>;
};
