
export interface UserHospital {
  hospitalId: number
  hospitalName: string
  hospitalStatus: 'PENDING' | 'ACTIVE' | 'REJECTED'
  membershipStatus: 'PENDING' | 'ACTIVE' | 'REVOKED'
  roles: string[]
}

export interface HospitalRegistrationRequest {
  name: string
  registrationNumber: string
  email: string
  phone: string
  address: string
  city: string
  state: string
  country: string
}

export interface HospitalRegistrationResponse {
  hospitalId: number
  hospitalName: string
  registrationNumber: string
  status: string
  message: string
}

export interface HospitalDashboard {
  hospitalId: number
  hospitalName: string
  hospitalStatus: string
  totalMembers: number
  activeMembers: number
  pendingMembers: number
}
