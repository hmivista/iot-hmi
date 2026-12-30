import Vue from 'vue'
import { closeActiveAlerts, presentAlert } from '@/services/iotAlert/alertPresenter'
import { parseStatusEventTime } from '@/constants/iotRealtime'

const state = {
  presenceConnectionState: 'idle',
  alarmConnectionState: 'idle',
  statusByDeviceId: {},
  latestStatusEvent: null,
  latestAlarmEvent: null
}

const mutations = {
  SET_PRESENCE_CONNECTION_STATE(state, connectionState) {
    state.presenceConnectionState = connectionState
  },
  SET_ALARM_CONNECTION_STATE(state, connectionState) {
    state.alarmConnectionState = connectionState
  },
  SET_LATEST_ALARM_EVENT(state, event) {
    state.latestAlarmEvent = event
  },
  APPLY_DEVICE_STATUS(state, event) {
    const key = String(event.deviceId)
    Vue.set(state.statusByDeviceId, key, event)
    state.latestStatusEvent = event
  },
  SET_DEVICE_STATUS_SNAPSHOT(state, event) {
    Vue.set(state.statusByDeviceId, String(event.deviceId), event)
  },
  RESET_PRESENCE_STATE(state) {
    state.presenceConnectionState = 'idle'
    state.alarmConnectionState = 'idle'
    state.statusByDeviceId = {}
    state.latestStatusEvent = null
    state.latestAlarmEvent = null
  }
}

const actions = {
  seedDeviceStatuses({ state, commit }, events) {
    const statusEvents = events || []
    statusEvents.forEach(event => {
      if (!event || event.deviceId == null) {
        return
      }
      const current = state.statusByDeviceId[String(event.deviceId)]
      const currentTime = current ? parseStatusEventTime(current.eventTime) : 0
      const nextTime = parseStatusEventTime(event.eventTime)
      if (current && currentTime && nextTime && nextTime < currentTime) {
        return
      }
      commit('SET_DEVICE_STATUS_SNAPSHOT', { ...event, seed: true })
    })
  },
  receiveDeviceStatus({ state, commit }, payload) {
    const event = payload && payload.event
    if (!event || event.deviceId == null) {
      return
    }
    const current = state.statusByDeviceId[String(event.deviceId)]
    const currentTime = current ? parseStatusEventTime(current.eventTime) : 0
    const nextTime = parseStatusEventTime(event.eventTime)
    if (current && currentTime && nextTime && nextTime < currentTime) {
      return
    }
    commit('APPLY_DEVICE_STATUS', event)
    if (payload.notify) {
      presentAlert(event)
    }
  },
  receiveVariableAlarm({ commit }, event) {
    if (event) {
      commit('SET_LATEST_ALARM_EVENT', event)
      presentAlert(event)
    }
  },
  resetPresenceState({ commit }) {
    closeActiveAlerts()
    commit('RESET_PRESENCE_STATE')
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
