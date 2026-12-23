import http from './http'

export function searchBooks(params) {
  return http.get('/books', { params })
}

export function getBook(id) {
  return http.get(`/books/${id}`)
}

export function getCopies(id) {
  return http.get(`/books/${id}/copies`)
}

export function createBook(payload) {
  return http.post('/books', payload)
}

export function updateBook(id, payload) {
  return http.put(`/books/${id}`, payload)
}
