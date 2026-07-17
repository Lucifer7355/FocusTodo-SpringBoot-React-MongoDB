import axios from 'axios';

const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

const axiosClient = axios.create({
  baseURL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const payload = error.response?.data;
    const message =
      payload?.message ||
      payload?.fieldErrors?.[0]?.message ||
      error.message ||
      'Something went wrong';
    return Promise.reject({
      status: error.response?.status,
      code: payload?.code,
      message,
      fieldErrors: payload?.fieldErrors || [],
      raw: error,
    });
  }
);

export default axiosClient;
