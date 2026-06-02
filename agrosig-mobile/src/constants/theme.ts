export const Colors = {
  primary: '#1B4332',
  primaryLight: '#2D6A4F',
  accent: '#E9C46A',
  accentLight: '#FDF3C8',

  background: '#FFFFFF',
  surface: '#F4F4F4',
  surfaceDark: '#1B4332',
  border: '#E0E0E0',

  textPrimary: '#1A1A1A',
  textSecondary: '#6B7280',
  textOnDark: '#FFFFFF',
  textAccent: '#E9C46A',

  success: '#2D6A4F',
  danger: '#EF4444',
  dangerLight: '#FEE2E2',
  warning: '#F59E0B',

  chartBar: '#2D6A4F',
  chartBarActive: '#E9C46A',
  chartLine: '#1B4332',
};

export const Typography = {
  fontSizeXS: 11,
  fontSizeSM: 13,
  fontSizeMD: 15,
  fontSizeLG: 17,
  fontSizeXL: 22,
  fontSizeXXL: 28,
  fontSizeDisplay: 36,

  fontWeightRegular: '400' as const,
  fontWeightMedium: '500' as const,
  fontWeightSemibold: '600' as const,
  fontWeightBold: '700' as const,
};

export const Spacing = {
  xs: 4,
  sm: 8,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
};

export const Radius = {
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
  full: 9999,
};

export const Shadow = {
  card: {
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.08,
    shadowRadius: 8,
    elevation: 3,
  },
};
