import http from './http'

export function myLoans() {
  return http.get('/me/loans')
}

export function allLoans(params) {
  return http.get('/loans', { params })
}

export function borrowBook(payload) {
  return http.post('/loans', payload)
}

export function returnLoan(id) {
  return http.post(`/loans/${id}/return`)
}
