/**
 * 前端个性化配置。
 * 名字和头像不再写死在代码里，而是从 Vite 环境变量读取（见 .env.example）。
 * 没有配置时用通用默认值，保证 clone 下来就能跑。
 */
import defaultAvatar from '@/image/avatar.svg'

export const personName = import.meta.env.VITE_PERSON_NAME || '小助手'
export const avatarUrl = import.meta.env.VITE_AVATAR_URL || defaultAvatar
