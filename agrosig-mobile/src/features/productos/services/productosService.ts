import { api } from '../../../lib/axios';
import { Producto } from '../types/producto.types';

export const productosService = {
  async listar(): Promise<Producto[]> {
    const response = await api.get('/api/productos');
    return response.data.datos;
  },
};
