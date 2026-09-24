import axios from 'axios';
import { storage } from './storage';

import { Platform } from 'react-native';

// Web y emulador Android usan IPs distintas para llegar al backend local
const API_BASE_URL = Platform.OS === 'web'
  ? 'http://localhost:8080'          // navegador en la misma PC
  : 'http://192.168.1.103:8080';    // celular fisico en el mismo WiFi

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
