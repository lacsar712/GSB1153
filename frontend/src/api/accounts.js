import request from '../utils/request'

export function getAccounts() {
  return request.get('/accounts')
}

export function getAccount(id) {
  return request.get(`/accounts/${id}`)
}

export function createAccount(data) {
  return request.post('/accounts', data)
}

export function updateAccount(id, data) {
  return request.put(`/accounts/${id}`, data)
}

export function deleteAccount(id) {
  return request.delete(`/accounts/${id}`)
}
