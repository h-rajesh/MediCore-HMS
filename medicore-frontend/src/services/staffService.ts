
import { getToken } from './authService'

import type {
  AddStaffRequest,
  HospitalStaff,
} from '../types/staff'
const API_BASE_URL = `${import.meta.env.VITE_API_BASE_URL}/api/hospitals`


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

// Retrieve all staff members of a hospital.
export function getHospitalStaff(
  hospitalId: number,
): Promise<HospitalStaff[]> {
  return apiRequest<HospitalStaff[]>(`/${hospitalId}/staff`)
}

// Invite a doctor or receptionist.
export function addHospitalStaff(
  hospitalId: number,
  request: AddStaffRequest,
): Promise<HospitalStaff> {
  return apiRequest<HospitalStaff>(`/${hospitalId}/staff`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  })
}

// Accept a pending hospital membership.
export function acceptHospitalMembership(
  hospitalId: number,
): Promise<HospitalStaff> {
  return apiRequest<HospitalStaff>(
    `/${hospitalId}/membership/accept`,
    {
      method: 'POST',
    },
  )
}

// Revoke an existing staff membership.
export function revokeHospitalStaff(
  hospitalId: number,
  userId: number,
): Promise<HospitalStaff> {
  return apiRequest<HospitalStaff>(
    `/${hospitalId}/staff/${userId}`,
    {
      method: 'DELETE',
    },
  )
}
