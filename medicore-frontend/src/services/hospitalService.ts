
import { getToken } from './authService'

import type {
  UserHospital,
  HospitalRegistrationRequest,
  HospitalRegistrationResponse,
  HospitalDashboard,
} from '../types/hospital'

const API_BASE_URL = `${import.meta.env.VITE_API_BASE_URL}/api`

async function apiRequest<T>(
  endpoint: string,
  options: RequestInit = {},
): Promise<T> {
  const token = getToken()

  if (!token) {
    throw new Error('You are not authenticated. Please log in again.')
  }

  const headers = new Headers(options.headers)
  headers.set('Authorization', `Bearer ${token}`)

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  })

  const data = await response.json().catch(() => null)

  if (!response.ok) {
    throw new Error(
      data?.message || `Request failed with status ${response.status}`,
    )
  }

  return data as T
}

export function getUserHospitals(): Promise<UserHospital[]> {
  return apiRequest<UserHospital[]>('/auth/me/hospitals')
}

export function registerHospital(
  hospital: HospitalRegistrationRequest,
): Promise<HospitalRegistrationResponse> {
  return apiRequest<HospitalRegistrationResponse>('/hospitals/register', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(hospital),
  })
}

export function getHospitalDashboard(
  hospitalId: number,
): Promise<HospitalDashboard> {
  return apiRequest<HospitalDashboard>(
    `/hospitals/${hospitalId}/dashboard`,
  )
}
