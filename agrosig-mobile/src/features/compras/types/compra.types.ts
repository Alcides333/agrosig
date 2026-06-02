export interface CompraRequest {
  proveedor: string;
  productoId: number;
  cantidad: number;
  costoUnitario: number;
  fechaCompra: string;
  numeroFactura?: string;
}
