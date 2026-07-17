import axiosClient from './axiosClient';

export const collaborationApi = {
  create(payload = { seedFromPersonal: true }) {
    return axiosClient.post('/collaborations', payload).then((res) => res.data);
  },

  get(collaborationId) {
    return axiosClient.get(`/collaborations/${collaborationId}`).then((res) => res.data);
  },

  listByOwner(ownerId) {
    return axiosClient
      .get('/collaborations', { params: { ownerId } })
      .then((res) => res.data);
  },

  remove(collaborationId) {
    return axiosClient.delete(`/collaborations/${collaborationId}`).then((res) => res.data);
  },
};
