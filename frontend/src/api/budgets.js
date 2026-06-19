import request from '../utils/request'

export function getBudgets(params) {
  return request.get('/budgets', { params })
}

export function getBudget(id) {
  return request.get(`/budgets/${id}`)
}

export function createBudget(data) {
  return request.post('/budgets', data)
}

export function updateBudget(id, data) {
  return request.put(`/budgets/${id}`, data)
}

export function deleteBudget(id) {
  return request.delete(`/budgets/${id}`)
}
