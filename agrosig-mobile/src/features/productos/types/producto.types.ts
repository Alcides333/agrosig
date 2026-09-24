export type EstadoStock = 'NORMAL' | 'STOCK_BAJO' | 'SIN_STOCK';

export interface Producto {
  id: number;
  nombre: string;
  descripcion: string | null;
  precioCompra: number;
  precioVenta: number;
  stockActual: number;
  stockMinimo: number;
  unidadMedida: string | null;
  estado: EstadoStock;
  categoriaId: number | null;
  categoriaNombre: string | null;
  activo: boolean;
}

export interface ProductoRequest {
  nombre: string;
  descripcion?: string;
  precioCompra: number;
  precioVenta: number;
  stockActual: number;
  stockMinimo?: number;
  unidadMedida?: string;
  categoriaId?: number | null;
}

export interface ListarProductosParams {
  search?: string;
  categoriaId?: number;
}
