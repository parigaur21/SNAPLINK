import api from './api';

const urlService = {
  createUrl: async (originalUrl, customAlias, expiresAt) => {
    const payload = { originalUrl };
    if (customAlias) payload.customAlias = customAlias;
    if (expiresAt) payload.expiresAt = expiresAt;
    const response = await api.post('/urls', payload);
    return response.data;
  },

  getUrls: async (page = 0, size = 10, sortBy = 'createdAt', sortDirection = 'desc', search = '') => {
    const response = await api.get('/urls', {
      params: { page, size, sortBy, sortDirection, search },
    });
    return response.data;
  },

  getUrlById: async (id) => {
    const response = await api.get(`/urls/${id}`);
    return response.data;
  },

  updateUrl: async (id, originalUrl, customAlias, expiresAt, active) => {
    const response = await api.put(`/urls/${id}`, { originalUrl, customAlias, expiresAt, active });
    return response.data;
  },

  deleteUrl: async (id) => {
    const response = await api.delete(`/urls/${id}`);
    return response.data;
  },
};

export default urlService;
