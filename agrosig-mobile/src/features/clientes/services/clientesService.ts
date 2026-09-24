import { api } from '../../../lib/axios';
import { Cliente, ClienteRequest } from '../types/cliente.types';

export const clientesService = {
  async listar(): Promise<Cliente[]> {
    const response = await api.get('/api/creditos/clientes');
    return response.data.datos;
  },

  async crear(data: ClienteRequest): Promise<Cliente> {
    const response = await api.post('/api/creditos/clientes', data);
    return response.data.datos;
  },
};
