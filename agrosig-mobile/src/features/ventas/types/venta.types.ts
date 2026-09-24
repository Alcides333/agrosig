export type EstadoVenta = 'ACTIVA' | 'ANULADA';
export type TipoPago = 'CONTADO' | 'CREDITO';

export interface ItemVentaRequest {
  productoId: number;
  cantidad: number;
}

export interface VentaRequest {
  nombreCliente?: string;
  clienteId?: number;
  diasParaPagar?: number;
  tipoPago: TipoPago;
  items: ItemVentaRequest[];
}

export interface ItemVentaResponse {
  productoId: number;
  nombreProducto: string;
  cantidad: number;
  precioUnitario: number;
  subtotal: number;
}

export interface VentaResponse {
  id: number;
  fechaVenta: string;
  nombreCliente: string | null;
  clienteId: number | null;
  totalVenta: number;
  tipoPago: TipoPago;
  estado: EstadoVenta;
  items: ItemVentaResponse[];
}

export type Periodo = 'hoy' | 'semana' | 'mes';
