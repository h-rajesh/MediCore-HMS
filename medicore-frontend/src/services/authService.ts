
import type {
  LoginRequest,
  LoginResponse,
  RegisterRequest,
  RegisterResponse,
} from '../types/auth'

const API_BASE_URL = `${import.meta.env.VITE_API_BASE_URL}/api/auth`
const TOKEN_KEY = 'medicore_access_token'
const USER_KEY = 'medicore_user'

async function readError(response: Response): Promise<string> {
  try {
    const data = await response.json()
    return data.message || data.error || 'Request failed'
  } catch {
    return 'Request failed. Please try again.'
  }
}

export async function register(
  data: RegisterRequest,
): Promise<RegisterResponse> {
  const response = await fetch(`${API_BASE_URL}/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })

  if (!response.ok) {
    throw new Error(await readError(response))
  }

  return response.json()
}

export async function login(
  data: LoginRequest,
): Promise<LoginResponse> {
  const response = await fetch(`${API_BASE_URL}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })

  if (!response.ok) {
    throw new Error(await readError(response))
  }

  const result: LoginResponse = await response.json()

  localStorage.setItem(TOKEN_KEY, result.accessToken)

  const user = {
    userId: result.userId,
    fullName: result.fullName,
    email: result.email,
    platformRoles: result.platformRoles,
  }

  localStorage.setItem(USER_KEY, JSON.stringify(user))

  return result
}

export function logout(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function getStoredUser() {
  const value = localStorage.getItem(USER_KEY)

  if (!value) return null

  try {
    return JSON.parse(value) as {
      userId: number
      fullName: string
      email: string
      platformRoles: string[]
    }
  } catch {
    logout()
    return null
  }
}
