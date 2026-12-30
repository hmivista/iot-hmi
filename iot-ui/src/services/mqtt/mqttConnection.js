import mqtt from 'mqtt'
import { MQTT_WEB_USERNAME, MQTT_WEB_PASSWORD } from '@/constants/iotRealtime'

export default class MqttConnection {
  constructor(options = {}) {
    this.url = options.url
    this.clientIdPrefix = options.clientIdPrefix || 'iot-web-'
    this.reconnectPeriod = options.reconnectPeriod || 4000
    this.connectTimeout = options.connectTimeout || 10000
    this.keepalive = options.keepalive || 60
    // 内置 Broker 开了账号认证（mqtt.broker.auth-enabled），匿名连接会被直接拒掉，
    // 所以这里默认带上网页只读账号（.env 里的 VUE_APP_MQTT_USERNAME/PASSWORD）。
    this.username = options.username !== undefined ? options.username : MQTT_WEB_USERNAME
    this.password = options.password !== undefined ? options.password : MQTT_WEB_PASSWORD
    this.onConnect = options.onConnect || null
    this.onMessage = options.onMessage || null
    this.onError = options.onError || null
    this.onDisconnect = options.onDisconnect || null
    this.onReconnect = options.onReconnect || null
    this.client = null
    this.manuallyDisconnected = false
  }

  get connected() {
    return Boolean(this.client && this.client.connected)
  }

  connect() {
    if (!this.url || this.client) {
      return
    }
    this.manuallyDisconnected = false
    const client = mqtt.connect(this.url, {
      clientId: this.clientIdPrefix + Math.random().toString(16).slice(2, 10),
      clean: true,
      reconnectPeriod: this.reconnectPeriod,
      connectTimeout: this.connectTimeout,
      keepalive: this.keepalive,
      username: this.username || undefined,
      password: this.password || undefined
    })
    this.client = client
    client.on('connect', () => {
      if (this.onConnect) {
        this.onConnect()
      }
    })
    client.on('message', (topic, payload, packet) => {
      if (this.onMessage) {
        this.onMessage(topic, payload, packet)
      }
    })
    client.on('error', (error) => {
      // 账号被拒属于配置问题，重连一万次也没用，直接停掉，避免日志被刷屏
      const message = String((error && error.message) || error || '')
      if (/not authori[sz]ed|bad user ?name or password|connection refused/i.test(message)) {
        this.authFailed = true
        this.manuallyDisconnected = true
        if (client && client.end) {
          client.end(true)
        }
        this.client = null
      }
      if (this.onError) {
        this.onError(error)
      }
    })
    client.on('offline', () => this.handleDisconnect('offline'))
    client.on('close', () => this.handleDisconnect('close'))
    client.on('reconnect', () => {
      if (this.onReconnect) {
        this.onReconnect()
      }
    })
  }

  handleDisconnect(reason) {
    if (!this.manuallyDisconnected && this.onDisconnect) {
      this.onDisconnect(reason)
    }
  }

  subscribe(topics, options = { qos: 1 }) {
    if (!this.client || !this.connected || !topics || !topics.length) {
      return Promise.reject(new Error('MQTT client is not connected'))
    }
    return new Promise((resolve, reject) => {
      this.client.subscribe(topics, options, (error, granted) => {
        if (error) {
          reject(error)
          return
        }
        const rejected = (granted || []).filter(item => item.qos === 128)
        if (rejected.length) {
          reject(new Error(`MQTT subscription rejected: ${rejected.map(item => item.topic).join(', ')}`))
          return
        }
        resolve(granted || [])
      })
    })
  }

  unsubscribe(topics) {
    if (!this.client || !this.connected || !topics || !topics.length) {
      return Promise.resolve()
    }
    return new Promise((resolve, reject) => {
      this.client.unsubscribe(topics, error => {
        if (error) {
          reject(error)
          return
        }
        resolve()
      })
    })
  }

  disconnect() {
    if (!this.client) {
      return
    }
    this.manuallyDisconnected = true
    try {
      this.client.end(true)
    } catch (e) {
      // ignore disconnect errors
    }
    this.client = null
  }
}
