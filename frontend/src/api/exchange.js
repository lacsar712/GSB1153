import request from '../utils/request'

export function getExchangeRate(from = 'CNY', to = 'USD') {
  return request.get('/exchange/rate', { params: { from, to } })
}

export function convert(amount, from = 'CNY', to = 'USD') {
  return request.get('/exchange/convert', { params: { amount, from, to } })
}
