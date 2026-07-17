import axiosClient from './axiosClient';

export const todoApi = {
  list(params = {}) {
    return axiosClient.get('/todos', { params }).then((res) => res.data);
  },

  getById(id) {
    return axiosClient.get(`/todos/${id}`).then((res) => res.data);
  },

  create(payload) {
    return axiosClient.post('/todos', payload).then((res) => res.data);
  },

  update(id, payload) {
    return axiosClient.put(`/todos/${id}`, payload).then((res) => res.data);
  },

  remove(id) {
    return axiosClient.delete(`/todos/${id}`);
  },
};
