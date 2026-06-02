export interface ReporteResumen {
  ventasTotales: number;
  comprasTotales: number;
  gananciaNeta: number;
  variacionVentas: number;
  tendenciaVentas: { dia: number; valor: number }[];
}
