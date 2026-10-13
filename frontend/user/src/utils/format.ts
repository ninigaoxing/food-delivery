/** 距离展示：800 -> "800m"，1500 -> "1.5km" */
export function formatDistance(meter: number): string {
  if (!Number.isFinite(meter) || meter <= 0) return '-'
  return meter < 1000 ? `${meter}m` : `${(meter / 1000).toFixed(1)}km`
}

/** 时间展示：接口返回 yyyy-MM-dd HH:mm:ss，原样返回；空值返回占位 */
export function formatDateTime(time: string | null | undefined): string {
  return time && time.length > 0 ? time : '-'
}

/** 仅取 HH:mm 部分，用于时间轴与倒计时 */
export function formatTimeShort(time: string | null | undefined): string {
  if (!time) return ''
  const match = /(\d{2}:\d{2})/.exec(time)
  return match ? match[1] : time
}

/** 倒计时展示：剩余毫秒 -> "02:15:30" 或 "15:30" */
export function formatCountdown(remainMs: number): string {
  const total = Math.max(0, Math.floor(remainMs / 1000))
  const hours = Math.floor(total / 3600)
  const minutes = Math.floor((total % 3600) / 60)
  const seconds = total % 60
  const pad = (value: number) => String(value).padStart(2, '0')
  return hours > 0 ? `${pad(hours)}:${pad(minutes)}:${pad(seconds)}` : `${pad(minutes)}:${pad(seconds)}`
}

/** 手机号脱敏：13800138000 -> 138****8000 */
export function maskPhone(phone: string): string {
  return /^\d{11}$/.test(phone) ? phone.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') : phone
}
