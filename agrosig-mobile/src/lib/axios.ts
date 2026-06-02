import axios from 'axios';
import { storage } from './storage';

import { Platform } from 'react-native';

// Web y emulador Android usan IPs distintas para llegar al backend local
// DESARROLLO LOCAL:
// const API_BASE_URL = Platform.OS === 'web' ? 'http://localhost:8080' : 'http://10.0.2.2:8080';

// DEMO CON NGROK (cambia la URL cada vez que reinicies ngrok):
const API_BASE_URL = 'https://abc123.ngrok-free.app';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

api.interceptors.request.use(
  async (config) => {
    const token = await storage.getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      await storage.clearAll();
    }
    return Promise.reject(error);
  }
);
