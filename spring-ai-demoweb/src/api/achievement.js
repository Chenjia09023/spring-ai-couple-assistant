/** 成就打卡接口 /api/achievements */
import { requestJson, withParams } from './http'

/** 100 件小事清单 */
export const listCatalog = () => requestJson('/api/achievements', '/catalog')

/** 已完成记录 */
export const listCheckins = () => requestJson('/api/achievements', '/checkins')

/** 打卡；doneDate 不传则后端取今天 */
export function checkin(code, doneDate, note) {
  return requestJson('/api/achievements', withParams('/checkin', { code, doneDate, note }), {
    method: 'POST'
  })
}

/** 撤销打卡 */
export const undoCheckin = (code) =>
  requestJson('/api/achievements', `/checkin/${encodeURIComponent(code)}`, { method: 'DELETE' })
