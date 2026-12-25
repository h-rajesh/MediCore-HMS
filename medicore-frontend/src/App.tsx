
import { useEffect, useState } from 'react'
import {
  BrowserRouter,
  Link,
  Navigate,
  Route,
  Routes,
} from 'react-router-dom'

import { AuthProvider } from './context/AuthContext'
import { useAuth } from './context/useAuth'

import Login from './pages/auth/Login'
import Register from './pages/auth/Register'
import HospitalDashboard from './pages/hospital/HospitalDashboard'

import { getUserHospitals } from './services/hospitalService'
import type { UserHospital } from './types/hospital'

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated } = useAuth()

  return isAuthenticated ? children : <Navigate to="/login" replace />
}

function Dashboard() {
  const { user, signOut } = useAuth()

  const [hospitals, setHospitals] = useState<UserHospital[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    async function loadHospitals() {
      try {
        setLoading(true)
        setError('')
        const data = await getUserHospitals()
        setHospitals(data)
      } catch (err) {
        setError(
          err instanceof Error ? err.message : 'Unable to load hospitals.',
        )
      } finally {
        setLoading(false)
      }
    }

    loadHospitals()
  }, [])

  return (
    <main className="min-h-screen bg-slate-100">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
          <div>
            <h1 className="text-2xl font-bold text-blue-700">
              MediCore HMS
            </h1>
            <p className="text-sm text-slate-500">
              Hospital Management System
            </p>
          </div>

          <button
            onClick={signOut}
            className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700"
          >
            Sign out
          </button>
        </div>
      </header>

      <section className="mx-auto max-w-6xl px-6 py-10">
        <div className="mb-8">
          <h2 className="text-3xl font-bold text-slate-900">
            Welcome, {user?.fullName}
          </h2>
          <p className="mt-2 text-slate-600">
            Manage your hospital registrations and memberships.
          </p>
        </div>

        <div className="mb-6">
          <h3 className="text-xl font-semibold text-slate-900">
            Your Hospitals
          </h3>
        </div>

        {loading && (
          <p className="text-slate-600">Loading your hospitals...</p>
        )}

        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-red-700">
            {error}
          </div>
        )}

        {!loading && !error && hospitals.length === 0 && (
          <div className="rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center">
            <h4 className="text-lg font-semibold text-slate-900">
              No hospitals found
            </h4>
            <p className="mt-2 text-slate-600">
              You haven't registered or joined any hospitals yet.
            </p>
          </div>
        )}

        {!loading && !error && hospitals.length > 0 && (
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {hospitals.map((hospital) => {
              const canAccessDashboard =
                hospital.hospitalStatus === 'ACTIVE' &&
                hospital.membershipStatus === 'ACTIVE' &&
                hospital.roles.includes('ADMIN')

              return (
                <div
                  key={hospital.hospitalId}
                  className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
                >
                  <h4 className="text-lg font-semibold text-slate-900">
                    {hospital.hospitalName}
                  </h4>

                  <p className="mt-2 text-sm text-slate-500">
                    Hospital ID: {hospital.hospitalId}
                  </p>

                  <div className="mt-5 space-y-3">
                    <div className="flex justify-between text-sm">
                      <span className="text-slate-500">
                        Hospital Status
                      </span>
                      <span className="font-medium text-slate-800">
                        {hospital.hospitalStatus}
                      </span>
                    </div>

                    <div className="flex justify-between text-sm">
                      <span className="text-slate-500">Membership</span>
                      <span className="font-medium text-slate-800">
                        {hospital.membershipStatus}
                      </span>
                    </div>

                    <div className="border-t border-slate-100 pt-3">
                      <p className="text-sm text-slate-500">Your Roles</p>
                      <div className="mt-2 flex flex-wrap gap-2">
                        {hospital.roles.map((role) => (
                          <span
                            key={role}
                            className="rounded-full bg-blue-100 px-3 py-1 text-xs font-medium text-blue-700"
                          >
                            {role}
                          </span>
                        ))}
                      </div>
                    </div>
                  </div>

                  {canAccessDashboard && (
                    <Link
                      to={`/hospitals/${hospital.hospitalId}`}
                      className="mt-6 block w-full rounded-lg bg-blue-600 px-4 py-2 text-center text-sm font-medium text-white hover:bg-blue-700"
                    >
                      Open Hospital Dashboard
                    </Link>
                  )}

                  {hospital.hospitalStatus === 'PENDING' && (
                    <p className="mt-5 rounded-lg bg-amber-50 p-3 text-sm text-amber-700">
                      Awaiting hospital approval.
                    </p>
                  )}

                  {hospital.membershipStatus === 'PENDING' &&
                    hospital.hospitalStatus !== 'PENDING' && (
                      <p className="mt-5 rounded-lg bg-amber-50 p-3 text-sm text-amber-700">
                        Your membership is awaiting activation.
                      </p>
                    )}

                  {hospital.membershipStatus === 'REVOKED' && (
                    <p className="mt-5 rounded-lg bg-red-50 p-3 text-sm text-red-700">
                      Your hospital membership has been revoked.
                    </p>
                  )}
                </div>
              )
            })}
          </div>
        )}
      </section>
    </main>
  )
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <Dashboard />
          </ProtectedRoute>
        }
      />

      <Route
        path="/hospitals/:hospitalId"
        element={
          <ProtectedRoute>
            <HospitalDashboard />
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
