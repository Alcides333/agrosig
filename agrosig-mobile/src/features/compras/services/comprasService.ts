import { api } from '../../../lib/axios';
import { CompraRequest } from '../types/compra.types';

export const comprasService = {
  async registrar(data: CompraRequest): Promise<unknown> {
    const response = await api.post('/api/compras', data);
    return response.data.datos;
  },
};
