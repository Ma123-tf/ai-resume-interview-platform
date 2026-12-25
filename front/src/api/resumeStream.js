/**
 * 简历流式解析（SSE）
 * 后端事件：start / delta{chars,stage,elapsedMs} / done{id,status,matchScore} / error{message}
 */
export async function streamParse(payload, handlers = {}) {
  const { onStart, onDelta, onDone, onError } = handlers
  const token = localStorage.getItem('accessToken')
  const res = await fetch('/api/resume/parse/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {})
    },
    body: JSON.stringify(payload)
  })

  const contentType = res.headers.get('content-type') || ''
  // 鉴权失败等异常会返回普通 JSON，不是事件流
  if (!contentType.includes('text/event-stream') || !res.body) {
    let msg = '解析服务异常，请稍后重试'
    try {
      const json = await res.json()
      msg = json.msg || msg
      if (json.code === 401) {
        localStorage.removeItem('accessToken')
        localStorage.removeItem('refreshToken')
        localStorage.removeItem('userInfo')
        if (location.pathname !== '/login') {
          location.replace('/login')
        }
      }
    } catch (e) {
      // ignore
    }
    throw new Error(msg)
  }

  const reader = res.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })

    let idx
    while ((idx = buffer.indexOf('\n\n')) >= 0) {
      const chunk = buffer.slice(0, idx)
      buffer = buffer.slice(idx + 2)
      const ev = parseEvent(chunk)
      if (!ev) continue

      if (ev.event === 'start') {
        onStart && onStart(ev.data)
      } else if (ev.event === 'delta') {
        onDelta && onDelta(ev.data)
      } else if (ev.event === 'done') {
        onDone && onDone(ev.data)
        return ev.data
      } else if (ev.event === 'error') {
        const msg = (ev.data && ev.data.message) || '解析失败'
        if (onError) onError(ev.data)
        throw new Error(msg)
      }
    }
  }
  return null
}

function parseEvent(chunk) {
  let event = ''
  const dataLines = []
  for (const line of chunk.split('\n')) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trim())
    }
  }
  if (!event) return null
  const raw = dataLines.join('\n')
  let data = raw
  try {
    data = JSON.parse(raw)
  } catch (e) {
    // 保持原始字符串
  }
  return { event, data }
}
