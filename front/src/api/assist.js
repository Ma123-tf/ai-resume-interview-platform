import request from '@/api/request'

export function getAsrConfig() {
  return request.get('/assist/asr-config')
}

export function getAssistAnswer(data) {
  return request.post('/assist/answer', data)
}
