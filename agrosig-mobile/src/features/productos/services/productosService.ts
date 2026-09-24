import { api } from '../../../lib/axios';
import { Producto, ProductoRequest, ListarProductosParams } from '../types/producto.types';

export const productosService = {
  async listar(params?: ListarProductosParams): Promise<Producto[]> {
    const response = await api.get('/api/inventario/productos', { params });
    return response.data.datos;
  },

  async obtenerPorId(id: number): Promise<Producto> {
    const response = await api.get(`/api/inventario/productos/${id}`);
    return response.data.datos;
  },

  async crear(data: ProductoRequest): Promise<Producto> {
    const response = await api.post('/api/inventario/productos', data);
    return response.data.datos;
  },

  async actualizar(id: number, data: ProductoRequest): Promise<Producto> {
    const response = await api.put(`/api/inventario/productos/${id}`, data);
    return response.data.datos;
  },

  async eliminar(id: number): Promise<void> {
    await api.delete(`/api/inventario/productos/${id}`);
  },
};
