import http from './http'

export function searchEvents(params) {
  return http.get('/events', { params })
}

export function getEvent(id) {
  return http.get(`/events/${id}`)
}

export function createEvent(payload) {
  return http.post('/events', payload)
}

export function updateEvent(id, payload) {
  return http.put(`/events/${id}`, payload)
}
