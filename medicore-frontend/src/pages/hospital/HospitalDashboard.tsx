
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'

import { getHospitalDashboard } from '../../services/hospitalService'
import {
  addHospitalStaff,
  getHospitalStaff,
  revokeHospitalStaff,
} from '../../services/staffService'

import type { HospitalDashboard as HospitalDashboardData } from '../../types/hospital'
import type { HospitalStaff, StaffRole } from '../../types/staff'

function HospitalDashboard() {
  const { hospitalId } = useParams<{ hospitalId: string }>()
  const id = Number(hospitalId)

  const [dashboard, setDashboard] =
    useState<HospitalDashboardData | null>(null)

  const [staff, setStaff] = useState<HospitalStaff[]>([])
  const [loading, setLoading] = useState(true)
  const [staffLoading, setStaffLoading] = useState(true)
  const [error, setError] = useState('')
  const [staffError, setStaffError] = useState('')
  const [message, setMessage] = useState('')

  const [email, setEmail] = useState('')
  const [role, setRole] = useState<StaffRole>('DOCTOR')
  const [submitting, setSubmitting] = useState(false)

  const loadStaff = useCallback(async () => {
    try {
      setStaffLoading(true)
      setStaffError('')

      const data = await getHospitalStaff(id)
      setStaff(data)
    } catch (err) {
      setStaffError(
        err instanceof Error ? err.message : 'Unable to load staff.',
      )
    } finally {
      setStaffLoading(false)
    }
  }, [id])

  useEffect(() => {
    async function loadDashboard() {
      if (!hospitalId || !Number.isInteger(id) || id <= 0) {
        setError('Invalid hospital ID.')
        setLoading(false)
        return
      }

      try {
        setLoading(true)
        setError('')

        const data = await getHospitalDashboard(id)
        setDashboard(data)
      } catch (err) {
        setError(
          err instanceof Error
            ? err.message
            : 'Unable to load hospital dashboard.',
        )
      } finally {
        setLoading(false)
      }
    }

    loadDashboard()
  }, [hospitalId, id])

  useEffect(() => {
    if (Number.isInteger(id) && id > 0) {
      loadStaff()
    }
  }, [id, loadStaff])

  async function handleInvite(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setMessage('')
    setStaffError('')

    if (!email.trim()) {
      setStaffError('Please enter a staff email address.')
      return
    }

    try {
      setSubmitting(true)

      await addHospitalStaff(id, {
        email: email.trim(),
        role,
      })

      setEmail('')
      setMessage('Staff invitation created successfully.')

      await loadStaff()
    } catch (err) {
      setStaffError(
        err instanceof Error ? err.message : 'Unable to invite staff.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleRevoke(userId: number) {
    const confirmed = window.confirm(
      'Are you sure you want to revoke this staff member’s access?',
    )

    if (!confirmed) return

    setMessage('')
    setStaffError('')

    try {
      await revokeHospitalStaff(id, userId)

      setMessage('Staff membership revoked successfully.')
      await loadStaff()
    } catch (err) {
      setStaffError(
        err instanceof Error ? err.message : 'Unable to revoke membership.',
      )
    }
  }

  if (loading) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-slate-100">
        <p className="text-slate-600">Loading hospital dashboard...</p>
      </main>
    )
  }

  if (error || !dashboard) {
    return (
      <main className="min-h-screen bg-slate-100 p-8">
        <div className="mx-auto max-w-4xl rounded-xl bg-white p-8 shadow-sm">
          <h2 className="text-xl font-bold text-red-600">
            Unable to load dashboard
          </h2>

          <p className="mt-2 text-slate-600">
            {error || 'Hospital dashboard not found.'}
          </p>

          <Link
            to="/dashboard"
            className="mt-6 inline-block rounded-lg bg-blue-600 px-5 py-2 text-white hover:bg-blue-700"
          >
            Back to hospitals
          </Link>
        </div>
      </main>
    )
  }

  const statistics = [
    {
      label: 'Total Members',
      value: dashboard.totalMembers,
      description: 'All hospital memberships',
    },
    {
      label: 'Active Members',
      value: dashboard.activeMembers,
      description: 'Currently active memberships',
    },
    {
      label: 'Pending Members',
      value: dashboard.pendingMembers,
      description: 'Awaiting membership activation',
    },
  ]

  return (
    <main className="min-h-screen bg-slate-100">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
          <div>
            <h1 className="text-2xl font-bold text-blue-700">
              MediCore HMS
            </h1>
            <p className="text-sm text-slate-500">
              Hospital Administration
            </p>
          </div>

          <Link
            to="/dashboard"
            className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Back to hospitals
          </Link>
        </div>
      </header>

      <section className="mx-auto max-w-6xl px-6 py-10">
        <div className="mb-8">
          <p className="text-sm font-medium text-blue-600">
            Hospital ID: {dashboard.hospitalId}
          </p>

          <h2 className="mt-2 text-3xl font-bold text-slate-900">
            {dashboard.hospitalName}
          </h2>

          <p className="mt-2 text-slate-600">
            Overview of your hospital's activity and memberships.
          </p>

          <span className="mt-4 inline-block rounded-full bg-green-100 px-3 py-1 text-sm font-medium text-green-700">
            {dashboard.hospitalStatus}
          </span>
        </div>

        <h3 className="mb-5 text-xl font-semibold text-slate-900">
          Hospital Overview
        </h3>

        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {statistics.map((statistic) => (
            <div
              key={statistic.label}
              className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
            >
              <p className="text-sm font-medium text-slate-500">
                {statistic.label}
              </p>

              <p className="mt-3 text-4xl font-bold text-slate-900">
                {statistic.value}
              </p>

              <p className="mt-2 text-sm text-slate-500">
                {statistic.description}
              </p>
            </div>
          ))}
        </div>

        <div className="mt-10">
          <div className="mb-5">
            <h3 className="text-xl font-semibold text-slate-900">
              Staff Management
            </h3>
            <p className="mt-1 text-sm text-slate-600">
              Invite doctors and receptionists to your hospital.
            </p>
          </div>

          <div className="mb-8 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
            <h4 className="text-lg font-semibold text-slate-900">
              Invite New Staff
            </h4>

            <form onSubmit={handleInvite} className="mt-5">
              <div className="grid gap-5 md:grid-cols-2">
                <div>
                  <label
                    htmlFor="staffEmail"
                    className="mb-2 block text-sm font-medium text-slate-700"
                  >
                    Staff Email
                  </label>

                  <input
                    id="staffEmail"
                    type="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    placeholder="doctor@example.com"
                    required
                    className="w-full rounded-lg border border-slate-300 px-4 py-3 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  />
                </div>

                <div>
                  <label
                    htmlFor="staffRole"
                    className="mb-2 block text-sm font-medium text-slate-700"
                  >
                    Staff Role
                  </label>

                  <select
                    id="staffRole"
                    value={role}
                    onChange={(event) =>
                      setRole(event.target.value as StaffRole)
                    }
                    className="w-full rounded-lg border border-slate-300 px-4 py-3 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
                  >
                    <option value="DOCTOR">Doctor</option>
                    <option value="RECEPTIONIST">Receptionist</option>
                  </select>
                </div>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="mt-5 rounded-lg bg-blue-600 px-6 py-3 font-medium text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {submitting ? 'Sending...' : 'Invite Staff'}
              </button>
            </form>
          </div>

          {message && (
            <div className="mb-5 rounded-lg border border-green-200 bg-green-50 p-4 text-green-700">
              {message}
            </div>
          )}

          {staffError && (
            <div className="mb-5 rounded-lg border border-red-200 bg-red-50 p-4 text-red-700">
              {staffError}
            </div>
          )}

          <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
            <div className="flex items-center justify-between border-b border-slate-200 p-6">
              <div>
                <h4 className="text-lg font-semibold text-slate-900">
                  Hospital Staff
                </h4>
                <p className="mt-1 text-sm text-slate-500">
                  Staff memberships and their current status.
                </p>
              </div>

              <button
                onClick={loadStaff}
                disabled={staffLoading}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
              >
                Refresh
              </button>
            </div>

            {staffLoading ? (
              <p className="p-6 text-slate-600">Loading staff...</p>
            ) : staff.length === 0 ? (
              <p className="p-6 text-slate-600">
                No staff memberships found.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="bg-slate-50 text-slate-600">
                    <tr>
                      <th className="px-6 py-4 font-medium">Name</th>
                      <th className="px-6 py-4 font-medium">Email</th>
                      <th className="px-6 py-4 font-medium">Role</th>
                      <th className="px-6 py-4 font-medium">Status</th>
                      <th className="px-6 py-4 font-medium">Action</th>
                    </tr>
                  </thead>

                  <tbody className="divide-y divide-slate-100">
                    {staff.map((member) => (
                      <tr key={member.membershipId}>
                        <td className="px-6 py-4 font-medium text-slate-900">
                          {member.fullName}
                        </td>

                        <td className="px-6 py-4 text-slate-600">
                          {member.email}
                        </td>

                        <td className="px-6 py-4 text-slate-600">
                          {member.roles.join(', ')}
                        </td>

                        <td className="px-6 py-4">
                          <span
                            className={`rounded-full px-3 py-1 text-xs font-medium ${
                              member.membershipStatus === 'ACTIVE'
                                ? 'bg-green-100 text-green-700'
                                : member.membershipStatus === 'PENDING'
                                  ? 'bg-amber-100 text-amber-700'
                                  : 'bg-red-100 text-red-700'
                            }`}
                          >
                            {member.membershipStatus}
                          </span>
                        </td>

                        <td className="px-6 py-4">
                          {member.membershipStatus === 'ACTIVE' &&
                            member.userId !== undefined &&
                            member.roles.some(
                              (staffRole) =>
                                staffRole === 'DOCTOR' ||
                                staffRole === 'RECEPTIONIST',
                            ) && (
                              <button
                                onClick={() => handleRevoke(member.userId)}
                                className="font-medium text-red-600 hover:text-red-800"
                              >
                                Revoke access
                              </button>
                            )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      </section>
    </main>
  )
}

export default HospitalDashboard
