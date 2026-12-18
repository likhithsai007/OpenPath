import axios from 'axios'

export const apiBaseUrl = import.meta.env.VITE_API_URL || 'http://localhost:8081/api'

export const api = axios.create({
  baseURL: apiBaseUrl,
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const raw = localStorage.getItem('openpath.auth')
  if (raw) {
    try { config.headers.Authorization = `Bearer ${JSON.parse(raw).token}` } catch { /* stale storage */ }
  }
  return config
})

export const resourcesApi = {
  list: (params) => api.get('/resources', { params }),
  get: (id) => api.get(`/resources/${id}`),
  create: (body) => api.post('/resources', body),
  upload: (body) => api.post('/resources/upload', body, { headers: { 'Content-Type': 'multipart/form-data' } }),
  submit: (id) => api.post(`/resources/${id}/submit`),
  review: (id, body) => api.patch(`/resources/${id}/review`, body),
  publish: (id) => api.post(`/resources/${id}/publish`),
  bookmark: (id) => api.post(`/resources/${id}/bookmarks`),
  unbookmark: (id) => api.delete(`/resources/${id}/bookmarks`),
}

export const bookmarksApi = {
  list: (params) => api.get('/bookmarks', { params }),
}

export const pathsApi = {
  list: (params) => api.get('/learning-paths', { params }),
  get: (id) => api.get(`/learning-paths/${id}`),
  create: (body) => api.post('/learning-paths', body),
  publish: (id) => api.post(`/learning-paths/${id}/publish`),
  enroll: (id) => api.post(`/learning-paths/${id}/enroll`),
}

export const resolveResourceUrl = (url) => {
  if (!url || /^https?:\/\//i.test(url)) return url
  const origin = apiBaseUrl.replace(/\/api\/?$/, '')
  return `${origin}${url.startsWith('/') ? url : `/${url}`}`
}
