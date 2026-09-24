import { api } from '../../../lib/axios';
import { Categoria, CategoriaRequest } from '../types/categoria.types';

export const categoriasService = {
  async listar(): Promise<Categoria[]> {
    const response = await api.get('/api/inventario/categorias');
    return response.data.datos;
  },

  async crear(data: CategoriaRequest): Promise<Categoria> {
    const response = await api.post('/api/inventario/categorias', data);
    return response.data.datos;
  },

  async actualizar(id: number, data: CategoriaRequest): Promise<Categoria> {
    const response = await api.put(`/api/inventario/categorias/${id}`, data);
    return response.data.datos;
  },

  async eliminar(id: number): Promise<void> {
    await api.delete(`/api/inventario/categorias/${id}`);
  },
};
