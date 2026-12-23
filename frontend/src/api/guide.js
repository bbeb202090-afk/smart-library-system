import http from './http'

export function getFloors() {
  return http.get('/floors')
}

export function getFloorGuide(floorId) {
  return http.get(`/floors/${floorId}/guide`)
}

export function searchPlaces(params) {
  return http.get('/places', { params })
}

export function getAreas() {
  return http.get('/areas')
}

export function updateArea(id, payload) {
  return http.put(`/areas/${id}`, payload)
}
