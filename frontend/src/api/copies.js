import http from './http'

export function createCopy(payload) {
  return http.post('/copies', payload)
}

export function updateCopy(id, payload) {
  return http.put(`/copies/${id}`, payload)
}
