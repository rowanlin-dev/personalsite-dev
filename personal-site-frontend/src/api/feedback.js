import request from './request'

export const submitFeedback = (data) => request.post('/feedback/submit', data)
export const getFeedbackList = (params) => request.get('/feedback/list', { params })
export const updateFeedbackStatus = (id, status) =>
  request.post('/feedback/status', null, { params: { id, status } })
export const deleteFeedback = (id) => request.post('/feedback/delete', null, { params: { id } })
export const getPendingCount = () => request.get('/feedback/pending-count')
