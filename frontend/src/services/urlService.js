import api from './api';

const unwrap = (response) => response.data.data;

const urlService = {
  create: (link) => api.post('/urls', link).then(unwrap),
  list: (params, signal) => api.get('/urls', { params, signal }).then(unwrap),
  stats: (signal) => api.get('/urls/stats', { signal }).then(unwrap),
  update: (id, link) => api.put(`/urls/${id}`, link).then(unwrap),
  remove: (id) => api.delete(`/urls/${id}`),
  analytics: (id, days, signal) => api.get(`/urls/${id}/analytics`, { params: { days }, signal }).then(unwrap),
};

export default urlService;
