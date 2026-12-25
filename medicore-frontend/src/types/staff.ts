
export type StaffRole = 'DOCTOR' | 'RECEPTIONIST'

export type MembershipStatus = 'PENDING' | 'ACTIVE' | 'REVOKED'

export interface AddStaffRequest {
  email: string
  role: StaffRole
}

export interface HospitalStaff {
  membershipId: number
  userId: number
  fullName: string
  email: string
  roles: string[]
  membershipStatus: MembershipStatus
  createdAt: string
}
