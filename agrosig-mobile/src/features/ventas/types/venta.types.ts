export interface ItemVentaRequest {
  productoId: number;
  cantidad: number;
}

export interface VentaRequest {
  nombreCliente?: string;
  tipoPago: 'CONTADO' | 'CREDITO';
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
  totalVenta: number;
  tipoPago: string;
  items: ItemVentaResponse[];
}
