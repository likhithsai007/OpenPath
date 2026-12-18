import { createContext, useContext, useMemo, useState } from 'react'
import { api } from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => {
    try { return JSON.parse(localStorage.getItem('openpath.auth')) || null } catch { return null }
  })
  const save = (data) => { setAuth(data); localStorage.setItem('openpath.auth', JSON.stringify(data)) }
  const login = async (body) => { const { data } = await api.post('/auth/login', body); save(data); return data }
  const register = async (body) => { const { data } = await api.post('/auth/register', body); save(data); return data }
  const logout = () => { setAuth(null); localStorage.removeItem('openpath.auth') }
  const value = useMemo(() => ({ auth, user: auth, login, register, logout }), [auth])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
