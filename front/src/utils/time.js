/** 后端时间格式为 yyyy-MM-dd HH:mm:ss，这里转成「刚刚 / 3 分钟前 / 昨天」等 */
export function fromNow(value) {
  if (!value) return ''
  const text = String(value).replace(' ', 'T')
  const time = new Date(text)
  if (Number.isNaN(time.getTime())) return String(value)

  const diff = Date.now() - time.getTime()
  if (diff < 60 * 1000) return '刚刚'
  if (diff < 60 * 60 * 1000) return Math.floor(diff / 60000) + ' 分钟前'
  if (diff < 24 * 60 * 60 * 1000) return Math.floor(diff / 3600000) + ' 小时前'
  if (diff < 7 * 24 * 60 * 60 * 1000) return Math.floor(diff / 86400000) + ' 天前'

  const y = time.getFullYear()
  const m = String(time.getMonth() + 1).padStart(2, '0')
  const d = String(time.getDate()).padStart(2, '0')
  return y === new Date().getFullYear() ? `${m}-${d}` : `${y}-${m}-${d}`
}
