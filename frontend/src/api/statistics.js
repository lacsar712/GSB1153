import request from '../utils/request'

export function getOverview() {
  return request.get('/statistics/overview')
}

export function getByCategory(type = 2) {
  return request.get('/statistics/by-category', { params: { type } })
}

export function getMonthlyStats(months = 6) {
  return request.get('/statistics/monthly', { params: { months } })
}

export function getByDateRange(startDate, endDate) {
  return request.get('/statistics/by-date-range', { params: { startDate, endDate } })
}
