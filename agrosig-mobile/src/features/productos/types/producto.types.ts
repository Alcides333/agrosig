export interface Producto {
  id: number;
  nombre: string;
  descripcion: string | null;
  precioCompra: number;
  precioVenta: number;
  stockActual: number;
  stockMinimo: number;
  unidadMedida: string | null;
  stockBajo: boolean;
  activo: boolean;
}
