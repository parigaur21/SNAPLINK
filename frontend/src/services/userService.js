import api from './api';

const userService = {
  getProfile: async () => {
    const response = await api.get('/users/profile');
    return response.data;
  },

  updateProfile: async (name, email) => {
    const response = await api.put('/users/profile', { name, email });
    return response.data;
  },
};

export default userService;
