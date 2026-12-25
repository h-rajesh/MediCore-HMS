
export interface RegisterRequest {
  fullName: string
  email: string
  password: string
}

export interface RegisterResponse {
  id: number
  fullName: string
  email: string
  message: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  userId: number
  fullName: string
  email: string
  platformRoles: string[]
}

export interface AuthUser {
  userId: number
  fullName: string
  email: string
  platformRoles: string[]
}
