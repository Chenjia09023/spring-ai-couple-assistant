/** 时光相册接口 /api/photos */
import { requestJson } from './http'

export const listPhotos = () => requestJson('/api/photos')

/** 上传照片：FormData，不能手动设置 Content-Type（浏览器要补 boundary） */
export const uploadPhoto = (form) => requestJson('/api/photos', '/upload', {
  method: 'POST',
  body: form
})

export const deletePhoto = (id) =>
  requestJson('/api/photos', `/${id}`, { method: 'DELETE' })

/** 图片地址，直接给 <img :src> */
export const photoUrl = (id) => `/api/photos/image/${id}`
