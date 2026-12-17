/** 纪念日接口 /api/anniversaries */
import { requestJson } from './http'

export const listAnniversaries = () => requestJson('/api/anniversaries')

export const createAnniversary = (data) => requestJson('/api/anniversaries', '', {
  method: 'POST',
  body: JSON.stringify(data)
})

export const updateAnniversary = (id, data) => requestJson('/api/anniversaries', `/${id}`, {
  method: 'PUT',
  body: JSON.stringify(data)
})

export const deleteAnniversary = (id) =>
  requestJson('/api/anniversaries', `/${id}`, { method: 'DELETE' })
