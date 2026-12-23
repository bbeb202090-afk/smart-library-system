import http from './http'

export function askAssistant(text) {
  return http.post('/assistant/query', { text })
}
