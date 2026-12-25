// 阿里云智能语音交互（NLS）实时语音识别浏览器客户端
// 通过 WebSocket 直连 nls-gateway，使用麦克风 PCM 音频做实时转写

function genId() {
  if (window.crypto && crypto.randomUUID) {
    return crypto.randomUUID().replace(/-/g, '')
  }
  let s = ''
  for (let i = 0; i < 32; i++) s += Math.floor(Math.random() * 16).toString(16)
  return s
}

function floatTo16BitPCM(input) {
  const output = new Int16Array(input.length)
  for (let i = 0; i < input.length; i++) {
    const s = Math.max(-1, Math.min(1, input[i]))
    output[i] = s < 0 ? s * 0x8000 : s * 0x7fff
  }
  return output
}

export class NlsAsrClient {
  constructor({ wsUrl, token, appKey, onResult, onIntermediate, onStatus, onError }) {
    this.wsUrl = wsUrl
    this.token = token
    this.appKey = appKey
    this.onResult = onResult || (() => {})
    this.onIntermediate = onIntermediate || (() => {})
    this.onStatus = onStatus || (() => {})
    this.onError = onError || (() => {})
    this.ws = null
    this.audioContext = null
    this.stream = null
    this.processor = null
    this.taskId = ''
    this.started = false
    this.closed = false
  }

  async start() {
    this.closed = false
    this.stream = await navigator.mediaDevices.getUserMedia({
      audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true }
    })

    const AudioCtx = window.AudioContext || window.webkitAudioContext
    this.audioContext = new AudioCtx({ sampleRate: 16000 })
    const source = this.audioContext.createMediaStreamSource(this.stream)
    this.processor = this.audioContext.createScriptProcessor(4096, 1, 1)
    const gain = this.audioContext.createGain()
    gain.gain.value = 0
    source.connect(this.processor)
    this.processor.connect(gain)
    gain.connect(this.audioContext.destination)

    const sep = this.wsUrl.includes('?') ? '&' : '?'
    this.ws = new WebSocket(this.wsUrl + sep + 'token=' + encodeURIComponent(this.token))
    this.ws.binaryType = 'arraybuffer'
    this.ws.onopen = () => this.sendStart()
    this.ws.onmessage = (evt) => this.handleMessage(evt)
    this.ws.onerror = () => {
      this.onStatus('error')
      this.onError(new Error('语音识别连接失败，请检查网络'))
    }
    this.ws.onclose = () => {
      if (!this.closed) this.onStatus('closed')
      this.started = false
      if (this.connectTimer) { clearTimeout(this.connectTimer); this.connectTimer = null }
    }

    // 连接超时保护：8 秒内没收到 TranscriptionStarted 就明确报错，而不是一直“连接中”
    this.connectTimer = setTimeout(() => {
      if (!this.started && !this.closed) {
        this.onStatus('error')
        this.onError(new Error('连接超时：请检查网络、麦克风权限或 ASR 配置'))
        this.stop()
      }
    }, 8000)

    this.processor.onaudioprocess = (e) => {
      if (this.closed) return
      const input = e.inputBuffer.getChannelData(0)
      const pcm = floatTo16BitPCM(input)
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(pcm.buffer)
      }
    }
  }

  sendStart() {
    this.taskId = genId()
    const cmd = {
      header: {
        name: 'StartTranscription',
        namespace: 'SpeechTranscriber',
        appkey: this.appKey,
        message_id: genId(),
        task_id: this.taskId,
        status: 0
      },
      payload: {
        format: 'pcm',
        sample_rate: 16000,
        enable_intermediate_result: true,
        enable_punctuation_prediction: true,
        enable_inverse_text_normalization: true,
        max_sentence_silence: 800
      }
    }
    this.ws.send(JSON.stringify(cmd))
  }

  handleMessage(evt) {
    if (typeof evt.data !== 'string') return
    let msg
    try {
      msg = JSON.parse(evt.data)
    } catch (e) {
      return
    }
    const name = msg && msg.header && msg.header.name
    const payload = msg.payload || {}
    if (name === 'TranscriptionStarted') {
      this.started = true
      if (this.connectTimer) { clearTimeout(this.connectTimer); this.connectTimer = null }
      this.onStatus('listening')
    } else if (name === 'TaskFailed') {
      const reason = (msg.header && msg.header.status_text) || '语音识别任务启动失败'
      this.onStatus('error')
      this.onError(new Error(reason))
      this.stop()
    } else if (name === 'TranscriptionResultChanged') {
      this.onIntermediate(payload.result || '')
    } else if (name === 'SentenceEnd') {
      const text = (payload.result || '').trim()
      if (text) this.onResult(text)
    }
  }

  stop() {
    this.closed = true
    if (this.connectTimer) { clearTimeout(this.connectTimer); this.connectTimer = null }
    try {
      if (this.ws && this.ws.readyState === WebSocket.OPEN && this.started) {
        this.ws.send(JSON.stringify({
          header: {
            name: 'StopTranscription',
            namespace: 'SpeechTranscriber',
            appkey: this.appKey,
            message_id: genId(),
            task_id: this.taskId,
            status: 0
          },
          payload: {}
        }))
      }
    } catch (e) {
      // ignore
    }
    try { if (this.ws) this.ws.close() } catch (e) { /* ignore */ }
    try { if (this.processor) this.processor.disconnect() } catch (e) { /* ignore */ }
    try { if (this.audioContext) this.audioContext.close() } catch (e) { /* ignore */ }
    try { if (this.stream) this.stream.getTracks().forEach((t) => t.stop()) } catch (e) { /* ignore */ }
    this.onStatus('stopped')
  }
}
