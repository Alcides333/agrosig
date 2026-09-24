import { api } from '../../../lib/axios';
import { VentaRequest, VentaResponse, Periodo } from '../types/venta.types';

export const ventasService = {
  async registrar(data: VentaRequest): Promise<VentaResponse> {
    const response = await api.post('/api/ventas', data);
    return response.data.datos;
  },

  async listar(periodo?: Periodo): Promise<VentaResponse[]> {
    const response = await api.get('/api/ventas', { params: periodo ? { periodo } : undefined });
    return response.data.datos;
  },

  async obtenerPorId(id: number): Promise<VentaResponse> {
    const response = await api.get(`/api/ventas/${id}`);
    return response.data.datos;
  },

  async anular(id: number): Promise<VentaResponse> {
    const response = await api.patch(`/api/ventas/${id}/anular`);
    return response.data.datos;
  },
};
