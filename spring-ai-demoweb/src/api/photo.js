/** 时光相册接口 /api/photos */
import { requestJson, fetchBlobUrl } from './http'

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

/**
 * 取图片的临时 blob URL 给 <img :src> 用。
 * 不能直接把 photoUrl 塞给 img——那样浏览器发的请求不带 token 会被 401。
 */
export const fetchPhotoBlob = (id) => fetchBlobUrl(photoUrl(id))
