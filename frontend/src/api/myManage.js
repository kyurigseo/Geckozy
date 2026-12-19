import {
  configureGuideSession,
  getGuideContext,
  saveGuideContext,
  getGuideLizards,
  getSelectedLizard,
  loadGuideAccountContext,
} from './guide.js'

import {
  getAccessToken,
  clearAccessToken,
} from './client'

export const MY_API_BASE = (
  import.meta.env.VITE_API_URL ||
  import.meta.env.VITE_API_BASE_URL ||
  import.meta.env.VITE_GUIDE_API_BASE_URL ||
  'http://34.64.99.93:8080'
).replace(/\/$/, '')

const getToken = () => getAccessToken()

export async function myRequest(
  path,
  { method = 'GET', body, signal } = {},
) {
  const accessToken = getToken()

  if (!accessToken) {
    throw new Error(
      '로그인이 필요합니다. 다시 로그인해주세요.',
    )
  }

  let response

  try {
    response = await fetch(`${MY_API_BASE}${path}`, {
      method,
      signal: signal || AbortSignal.timeout(10000),
      headers: {
        Authorization: `Bearer ${accessToken}`,
        ...(body === undefined
          ? {}
          : { 'Content-Type': 'application/json' }),
      },
      ...(body === undefined
        ? {}
        : { body: JSON.stringify(body) }),
    })
  } catch (error) {
    if (signal?.aborted) throw error

    throw new Error(
      '서버에 연결하지 못했습니다. 잠시 후 다시 시도해주세요.',
      { cause: error },
    )
  }

  if (response.status === 204 && response.ok) {
    return null
  }

  const result = await response.json().catch(() => null)

  if (
    !response.ok ||
    (result?.code != null &&
      (result.code < 200 || result.code >= 300))
  ) {
    const error = new Error(
      response.status === 401
        ? '로그인이 만료되었습니다. 다시 로그인해주세요.'
        : `${result?.message || '요청에 실패했습니다.'} (${response.status})`,
    )

    error.status = response.status
    error.code = result?.message

    throw error
  }

  if (!result || !Object.hasOwn(result, 'data')) {
    throw new Error(
      '서버 응답을 확인할 수 없습니다.',
    )
  }

  return result.data
}

export function mediaUrl(value) {
  if (!value) return ''

  if (/^https?:\/\//i.test(value) || value.startsWith('//')) return value
  if (/^[a-z][a-z0-9+.-]*:/i.test(value)) return ''

  return `${MY_API_BASE}/${value.replace(/^\/+/, '')}`
}

export function formatMyDate(value) {
  if (!value) return '—'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) return '—'

  return new Intl.DateTimeFormat('ko-KR', {
    timeZone: 'Asia/Seoul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(date)
}

// 도마뱀 관리
export async function getManagedLizards(signal) {
  const list = await getGuideLizards(signal)
  const selected = getSelectedLizard(list)

  const colors = [
    'beige',
    'orange',
    'yellow',
    'green',
    'blue',
  ]

  const items = await Promise.all(
    list.map(async (item, index) => {
      const detail = await myRequest(
        `/lizards/${encodeURIComponent(item.lizardId)}`,
        { signal },
      )

      const color = String(
        detail.characterColor || '',
      ).toLowerCase()

      return {
        id: item.lizardId,
        name: detail.name ?? item.name,
        species: detail.species ?? item.species,
        color: colors.includes(color)
          ? color
          : 'beige',
        tankName: `${index + 1}번 사육장`,
        selected:
          String(item.lizardId) ===
          String(selected?.lizardId),
      }
    }),
  )

  if (signal?.aborted) {
    throw new DOMException('Aborted', 'AbortError')
  }

  if (
    items.length &&
    String(getGuideContext().lizardId) !==
      String(selected?.lizardId)
  ) {
    await loadGuideAccountContext(
      signal,
      selected.lizardId,
    )
  }

  return items
}

// 카드 선택 시 서버의 실제 개체·사육장 정보를 연결합니다.
export async function selectManagedLizard(id) {
  await loadGuideAccountContext(undefined, id)
}

export async function deleteManagedLizard(id) {
  await myRequest(
    `/lizards/${encodeURIComponent(id)}`,
    { method: 'DELETE' },
  )

  const context = getGuideContext()

  const enclosures = context.enclosures?.filter(
    (tank) =>
      String(tank.lizardId) !== String(id),
  )

  const selected =
    String(context.lizardId) === String(id)

  saveGuideContext({
    ...(enclosures ? { enclosures } : {}),
    ...(selected
      ? {
          lizardId: null,
          enclosureId: null,
          enclosureInfo: null,
          preGuideId: null,
        }
      : {}),
  })
}

export async function getManagedProfile(signal) {
  const lizards = await getManagedLizards(signal)
  const selected = lizards.find(
    (item) => item.selected,
  )

  return selected
    ? {
        ...selected,
        geckoColor: selected.color,
      }
    : null
}

// 스크랩
export const VENTILATION_GUIDEBOOK_ID = 1

export async function getMyScraps(signal) {
  const data = await myRequest(
    '/guidebooks/scraps',
    { signal },
  )

  if (!Array.isArray(data?.guidebooks)) {
    throw new Error(
      '스크랩 목록 응답을 확인해주세요.',
    )
  }

  return data.guidebooks
}

export const getScrapPage = (id, page, signal) =>
  myRequest(
    `/guidebooks/${encodeURIComponent(id)}/pages/${page}`,
    { signal },
  )

export const changeScrap = (id, value) =>
  myRequest(
    `/guidebooks/${encodeURIComponent(id)}/scrap`,
    { method: value ? 'POST' : 'DELETE' },
  )

// 센서
async function getMyEnclosure(lizard, index, signal) {
  try {
    const { enclosureId } = await myRequest(
      `/enclosures?lizardId=${encodeURIComponent(lizard.lizardId)}`,
      { signal },
    )

    return {
      enclosureId,
      lizardId: lizard.lizardId,
      name: `${index + 1}번 사육장`,
    }
  } catch (error) {
    if (error.code === 'ENCLOSURE_NOT_FOUND') {
      return null
    }

    throw error
  }
}

export async function getMySensors(signal) {
  const lizards = await getGuideLizards(signal)
  const enclosures = (await Promise.all(
    lizards.map((lizard, index) => getMyEnclosure(lizard, index, signal)),
  )).filter(Boolean)

  if (!enclosures.length) {
    throw new Error(
      '사육장 정보를 먼저 연결해주세요.',
    )
  }

  const selected = getSelectedLizard(lizards)
  const selectedTank = enclosures.find(
    tank => String(tank.lizardId) === String(selected?.lizardId),
  )
  const records = await Promise.all(
    enclosures.map(async (tank) => {
      let data

      try {
        data = await myRequest(
          `/enclosures/${encodeURIComponent(tank.enclosureId)}/sensor/status`,
          { signal },
        )
      } catch (error) {
        if (error.code === 'SENSOR_NOT_FOUND') {
          return null
        }

        throw error
      }

      if (!data?.sensorId) {
        throw new Error(
          '센서 상태 응답을 확인해주세요.',
        )
      }

      return {
        ...data,
        enclosureId: tank.enclosureId,
        tank: tank.name || '—',
      }
    }),
  )

  const sensors = records.filter(Boolean)
  const registered = sensors.some(
    item => String(item.enclosureId) === String(selectedTank?.enclosureId),
  )
  return { sensors, availableTank: registered ? null : selectedTank }
}

export async function connectMySensor(deviceIdentifier, tank) {
  if (!tank?.enclosureId) throw new Error('등록할 사육장을 확인해주세요.')
  const { enclosureId } = tank
  const data = await myRequest(
    `/enclosures/${encodeURIComponent(enclosureId)}/sensor`,
    {
      method: 'POST',
      body: {
        deviceIdentifier: deviceIdentifier.trim(),
      },
    },
  )

  if (!data?.sensorId) {
    throw new Error(
      '센서 연결 응답을 확인해주세요.',
    )
  }

  return {
    ...data,
    enclosureId,
    tank: tank.name,
  }
}

// 로그아웃·탈퇴 후 개인정보 정리
export function clearMySession() {
  clearAccessToken()
  configureGuideSession(null)

  const exact = [
    'accessToken',
    'refreshToken',
    'selectedLizardId',
    'selectedEnclosureId',
    'geckozy-onboarding',
  ]

  for (const storage of [
    sessionStorage,
    localStorage,
  ]) {
    const keys = Array.from(
      { length: storage.length },
      (_, index) => storage.key(index),
    )

    for (const key of keys) {
      if (
        key &&
        (
          exact.includes(key) ||
          key.startsWith('geckozy.guide.') ||
          key.startsWith('geckozy.my.')
        )
      ) {
        storage.removeItem(key)
      }
    }
  }
}

export async function logoutAccount() {
  let serverLoggedOut = false

  try {
    if (getToken()) {
      await myRequest('/auth/logout', {
        method: 'POST',
      })

      serverLoggedOut = true
    }
  } catch {
    // 서버 요청이 실패해도 기기에서는 로그아웃합니다.
  } finally {
    clearMySession()
  }

  return { serverLoggedOut }
}

export async function deleteMyAccount() {
  // 실제 탈퇴 성공 시에만 로그인 정보를 삭제합니다.
  await myRequest('/users/me', {
    method: 'DELETE',
  })

  clearMySession()
}