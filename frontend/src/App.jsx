import React, { useEffect, useMemo, useState } from 'react'
import './style.css'

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const defaultRoomForm = {
  roomNumber: '',
  type: 'STANDARD',
  pricePerNight: '',
  capacity: 1,
  status: 'AVAILABLE',
  description: '',
  imageUrl: ''
}

const defaultCheckInForm = {
  roomId: '',
  guestName: '',
  guestPhone: '',
  guestEmail: '',
  checkInDate: '',
  expectedCheckOutDate: '',
  guestsCount: 1,
  advancePayment: 0,
  notes: ''
}

const typeOptions = ['STANDARD', 'DELUXE', 'SUITE']
const statusOptions = ['AVAILABLE', 'OCCUPIED', 'MAINTENANCE']

function formatMoney(value) {
  return `INR ${Number(value || 0).toLocaleString()}`
}

export default function App() {
  const [authMode, setAuthMode] = useState('login')
  const [authForm, setAuthForm] = useState({ fullName: '', phone: '', email: '', password: '' })
  const [token, setToken] = useState(localStorage.getItem('token') || '')
  const [currentUser, setCurrentUser] = useState(() => {
    const raw = localStorage.getItem('currentUser')
    return raw ? JSON.parse(raw) : null
  })
  const [error, setError] = useState('')

  const [dashboard, setDashboard] = useState(null)
  const [rooms, setRooms] = useState([])
  const [allBookings, setAllBookings] = useState([])
  const [myBookings, setMyBookings] = useState([])
  const [loading, setLoading] = useState(false)

  const [roomForm, setRoomForm] = useState(defaultRoomForm)
  const [editingRoomId, setEditingRoomId] = useState(null)

  const [checkInForm, setCheckInForm] = useState(defaultCheckInForm)
  const [receipt, setReceipt] = useState(null)

  const isAdmin = currentUser?.role === 'ADMIN'
  const authHeader = token ? { Authorization: `Bearer ${token}` } : {}

  const fetchWithAuth = async (url, options = {}) => {
    const response = await fetch(url, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...authHeader,
        ...(options.headers || {})
      }
    })

    if (!response.ok) {
      const data = await response.json().catch(() => null)
      throw new Error(data?.message || 'Request failed')
    }

    if (response.status === 204) return null
    return response.json()
  }

  const loadAll = async () => {
    if (!token) return
    setLoading(true)
    setError('')
    try {
      const roomPromise = fetchWithAuth(`${API_BASE}/rooms`)
      const userBookingsPromise = fetchWithAuth(`${API_BASE}/bookings/my`)

      if (isAdmin) {
        const [roomData, bookingData, dashData] = await Promise.all([
          roomPromise,
          fetchWithAuth(`${API_BASE}/bookings`),
          fetchWithAuth(`${API_BASE}/dashboard`)
        ])
        setRooms(roomData)
        setAllBookings(bookingData)
        setDashboard(dashData)
        setMyBookings([])
      } else {
        const [roomData, bookingData] = await Promise.all([roomPromise, userBookingsPromise])
        setRooms(roomData)
        setMyBookings(bookingData)
        setAllBookings([])
        setDashboard(null)
      }
    } catch (e) {
      if (String(e.message).toLowerCase().includes('unauthorized')) {
        logout()
      }
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadAll()
  }, [token, currentUser?.role])

  const saveAuth = (authResponse) => {
    setToken(authResponse.token)
    const user = {
      userId: authResponse.userId,
      fullName: authResponse.fullName,
      email: authResponse.email,
      role: authResponse.role
    }
    setCurrentUser(user)
    localStorage.setItem('token', authResponse.token)
    localStorage.setItem('currentUser', JSON.stringify(user))
  }

  const handleAuth = async (event) => {
    event.preventDefault()
    setError('')
    try {
      const endpoint = authMode === 'login' ? '/auth/login' : '/auth/signup'
      const payload = authMode === 'login'
        ? { email: authForm.email, password: authForm.password }
        : authForm

      const data = await fetchWithAuth(`${API_BASE}${endpoint}`, {
        method: 'POST',
        body: JSON.stringify(payload),
        headers: { 'Content-Type': 'application/json' }
      })
      saveAuth(data)
      setAuthForm({ fullName: '', phone: '', email: '', password: '' })
    } catch (e) {
      setError(e.message)
    }
  }

  const logout = () => {
    setToken('')
    setCurrentUser(null)
    setDashboard(null)
    setAllBookings([])
    setMyBookings([])
    localStorage.removeItem('token')
    localStorage.removeItem('currentUser')
  }

  const submitRoom = async (event) => {
    event.preventDefault()
    try {
      const payload = {
        ...roomForm,
        roomNumber: roomForm.roomNumber.trim().toUpperCase(),
        pricePerNight: Number(roomForm.pricePerNight),
        capacity: Number(roomForm.capacity)
      }
      const method = editingRoomId ? 'PUT' : 'POST'
      const url = editingRoomId ? `${API_BASE}/rooms/${editingRoomId}` : `${API_BASE}/rooms`
      await fetchWithAuth(url, { method, body: JSON.stringify(payload) })
      setRoomForm(defaultRoomForm)
      setEditingRoomId(null)
      await loadAll()
    } catch (e) {
      setError(e.message)
    }
  }

  const editRoom = (room) => {
    setEditingRoomId(room.id)
    setRoomForm({
      roomNumber: room.roomNumber,
      type: room.type,
      pricePerNight: room.pricePerNight,
      capacity: room.capacity,
      status: room.status,
      description: room.description || '',
      imageUrl: room.imageUrl || ''
    })
  }

  const deleteRoom = async (id) => {
    try {
      await fetchWithAuth(`${API_BASE}/rooms/${id}`, { method: 'DELETE' })
      await loadAll()
    } catch (e) {
      setError(e.message)
    }
  }

  const submitCheckIn = async (event) => {
    event.preventDefault()
    try {
      const payload = {
        ...checkInForm,
        roomId: Number(checkInForm.roomId),
        guestsCount: Number(checkInForm.guestsCount),
        advancePayment: Number(checkInForm.advancePayment)
      }
      await fetchWithAuth(`${API_BASE}/bookings/check-in`, {
        method: 'POST',
        body: JSON.stringify(payload)
      })
      setCheckInForm(defaultCheckInForm)
      await loadAll()
    } catch (e) {
      setError(e.message)
    }
  }

  const checkoutBooking = async (bookingId, amountDue = 0) => {
    try {
      await fetchWithAuth(`${API_BASE}/bookings/${bookingId}/check-out`, {
        method: 'POST',
        body: JSON.stringify({ paymentReceived: amountDue })
      })
      await loadAll()
    } catch (e) {
      setError(e.message)
    }
  }

  const loadReceipt = async (bookingId) => {
    try {
      const data = await fetchWithAuth(`${API_BASE}/bookings/${bookingId}/receipt`)
      setReceipt(data)
    } catch (e) {
      setError(e.message)
    }
  }

  const availableRooms = useMemo(() => rooms.filter(r => r.status === 'AVAILABLE'), [rooms])

  if (!token || !currentUser) {
    return (
      <main className="auth-shell">
        <section className="auth-card">
          <h1>Grand Horizon Hotel</h1>
          <p>Final project portal with secure login, role access, booking and billing receipt.</p>

          <div className="auth-toggle">
            <button className={authMode === 'login' ? 'active' : ''} onClick={() => setAuthMode('login')}>Login</button>
            <button className={authMode === 'signup' ? 'active' : ''} onClick={() => setAuthMode('signup')}>Sign Up</button>
          </div>

          <form className="grid-form" onSubmit={handleAuth}>
            {authMode === 'signup' && (
              <>
                <input placeholder="Full Name" value={authForm.fullName} onChange={e => setAuthForm(s => ({ ...s, fullName: e.target.value }))} required />
                <input placeholder="Phone" value={authForm.phone} onChange={e => setAuthForm(s => ({ ...s, phone: e.target.value }))} required />
              </>
            )}
            <input type="email" placeholder="Email" value={authForm.email} onChange={e => setAuthForm(s => ({ ...s, email: e.target.value }))} required />
            <input type="password" placeholder="Password" value={authForm.password} onChange={e => setAuthForm(s => ({ ...s, password: e.target.value }))} required />
            <button type="submit">{authMode === 'login' ? 'Login' : 'Create Account'}</button>
          </form>

          <div className="demo-box">
            <p><strong>Admin Demo:</strong> admin@hotel.com / Admin@123</p>
            <p><strong>User Demo:</strong> user@hotel.com / User@123</p>
          </div>
          {error && <p className="error">{error}</p>}
        </section>
      </main>
    )
  }

  return (
    <main className="app-shell">
      <header className="top-bar">
        <div>
          <h1>Grand Horizon Hotel</h1>
          <p>{isAdmin ? 'Admin Control Panel' : 'User Booking Dashboard'} | {currentUser.fullName}</p>
        </div>
        <button className="danger" onClick={logout}>Logout</button>
      </header>

      {error && <p className="error">{error}</p>}
      {loading && <p>Loading data...</p>}

      {isAdmin && dashboard && (
        <section className="stats-grid">
          <article className="stat-card"><h3>Total Rooms</h3><strong>{dashboard.totalRooms}</strong></article>
          <article className="stat-card"><h3>Active Check-ins</h3><strong>{dashboard.activeCheckIns}</strong></article>
          <article className="stat-card"><h3>Total Bookings</h3><strong>{dashboard.totalBookings}</strong></article>
          <article className="stat-card"><h3>Revenue</h3><strong>{formatMoney(dashboard.totalCollectedRevenue)}</strong></article>
        </section>
      )}

      <section className="panel">
        <h2>Room Gallery</h2>
        <div className="room-grid">
          {rooms.map(room => (
            <article key={room.id} className="room-card">
              <img src={room.imageUrl || 'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1000&q=80'} alt={room.roomNumber} />
              <div className="room-content">
                <h3>{room.roomNumber} - {room.type}</h3>
                <p>{room.description}</p>
                <p><strong>{formatMoney(room.pricePerNight)}</strong> | Capacity {room.capacity}</p>
                <span className={`tag ${room.status.toLowerCase()}`}>{room.status}</span>
                {isAdmin && (
                  <div className="row-actions">
                    <button className="secondary" onClick={() => editRoom(room)}>Edit</button>
                    <button className="danger" onClick={() => deleteRoom(room.id)}>Delete</button>
                  </div>
                )}
              </div>
            </article>
          ))}
        </div>
      </section>

      {isAdmin && (
        <>
          <section className="panel">
            <h2>{editingRoomId ? 'Edit Room' : 'Add Room'}</h2>
            <form className="grid-form" onSubmit={submitRoom}>
              <input placeholder="Room Number" value={roomForm.roomNumber} onChange={e => setRoomForm(s => ({ ...s, roomNumber: e.target.value }))} required />
              <select value={roomForm.type} onChange={e => setRoomForm(s => ({ ...s, type: e.target.value }))}>{typeOptions.map(t => <option key={t} value={t}>{t}</option>)}</select>
              <input type="number" placeholder="Price Per Night" value={roomForm.pricePerNight} onChange={e => setRoomForm(s => ({ ...s, pricePerNight: e.target.value }))} required />
              <input type="number" placeholder="Capacity" value={roomForm.capacity} onChange={e => setRoomForm(s => ({ ...s, capacity: e.target.value }))} required />
              <select value={roomForm.status} onChange={e => setRoomForm(s => ({ ...s, status: e.target.value }))}>{statusOptions.map(t => <option key={t} value={t}>{t}</option>)}</select>
              <input placeholder="Image URL" value={roomForm.imageUrl} onChange={e => setRoomForm(s => ({ ...s, imageUrl: e.target.value }))} />
              <textarea placeholder="Description" value={roomForm.description} onChange={e => setRoomForm(s => ({ ...s, description: e.target.value }))} />
              <button type="submit">{editingRoomId ? 'Update Room' : 'Create Room'}</button>
            </form>
          </section>

          <section className="panel">
            <h2>All Bookings (Admin Control)</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>User</th>
                    <th>Guest</th>
                    <th>Room</th>
                    <th>Stay</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {allBookings.map(booking => (
                    <tr key={booking.id}>
                      <td>{booking.userName}<br /><small>{booking.userEmail}</small></td>
                      <td>{booking.guestName}</td>
                      <td>{booking.roomNumber}</td>
                      <td>{booking.checkInDate}{' -> '}{booking.actualCheckOutDate || booking.expectedCheckOutDate}</td>
                      <td>{formatMoney(booking.finalAmount)}<br /><small>Paid: {formatMoney(booking.amountPaid)}</small></td>
                      <td>{booking.status} / {booking.paymentStatus}</td>
                      <td className="row-actions">
                        {booking.status === 'CHECKED_IN' && <button onClick={() => checkoutBooking(booking.id, booking.dueAmount)}>Check-out</button>}
                        <button className="secondary" onClick={() => loadReceipt(booking.id)}>Receipt</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}

      {!isAdmin && (
        <>
          <section className="panel">
            <h2>Book Your Stay (Check-in)</h2>
            <form className="grid-form" onSubmit={submitCheckIn}>
              <select value={checkInForm.roomId} onChange={e => setCheckInForm(s => ({ ...s, roomId: e.target.value }))} required>
                <option value="">Select Available Room</option>
                {availableRooms.map(room => <option key={room.id} value={room.id}>{room.roomNumber} - {room.type} - {formatMoney(room.pricePerNight)}</option>)}
              </select>
              <input placeholder="Guest Name" value={checkInForm.guestName} onChange={e => setCheckInForm(s => ({ ...s, guestName: e.target.value }))} required />
              <input placeholder="Guest Phone" value={checkInForm.guestPhone} onChange={e => setCheckInForm(s => ({ ...s, guestPhone: e.target.value }))} required />
              <input type="email" placeholder="Guest Email" value={checkInForm.guestEmail} onChange={e => setCheckInForm(s => ({ ...s, guestEmail: e.target.value }))} />
              <input type="date" value={checkInForm.checkInDate} onChange={e => setCheckInForm(s => ({ ...s, checkInDate: e.target.value }))} required />
              <input type="date" value={checkInForm.expectedCheckOutDate} onChange={e => setCheckInForm(s => ({ ...s, expectedCheckOutDate: e.target.value }))} required />
              <input type="number" min="1" placeholder="Guests Count" value={checkInForm.guestsCount} onChange={e => setCheckInForm(s => ({ ...s, guestsCount: e.target.value }))} required />
              <input type="number" min="0" placeholder="Advance Payment" value={checkInForm.advancePayment} onChange={e => setCheckInForm(s => ({ ...s, advancePayment: e.target.value }))} />
              <textarea placeholder="Notes" value={checkInForm.notes} onChange={e => setCheckInForm(s => ({ ...s, notes: e.target.value }))} />
              <button type="submit">Check In</button>
            </form>
          </section>

          <section className="panel">
            <h2>My Bookings</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Room</th>
                    <th>Dates</th>
                    <th>Status</th>
                    <th>Billing</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {myBookings.map(booking => (
                    <tr key={booking.id}>
                      <td>{booking.roomNumber}</td>
                      <td>{booking.checkInDate}{' -> '}{booking.actualCheckOutDate || booking.expectedCheckOutDate}</td>
                      <td>{booking.status} / {booking.paymentStatus}</td>
                      <td>Total: {formatMoney(booking.finalAmount)}<br /><small>Due: {formatMoney(booking.dueAmount)}</small></td>
                      <td className="row-actions">
                        {booking.status === 'CHECKED_IN' && <button onClick={() => checkoutBooking(booking.id, booking.dueAmount)}>Check-out</button>}
                        <button className="secondary" onClick={() => loadReceipt(booking.id)}>Receipt</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}

      {receipt && (
        <section className="panel receipt">
          <div className="receipt-head">
            <h2>Billing Receipt</h2>
            <button className="secondary" onClick={() => setReceipt(null)}>Close</button>
          </div>
          <p><strong>{receipt.hotelName}</strong></p>
          <p>Invoice: {receipt.invoiceNumber}</p>
          <p>Guest: {receipt.guestName} | {receipt.guestPhone}</p>
          <p>Room: {receipt.roomNumber}</p>
          <p>Stay: {receipt.checkInDate} to {receipt.checkOutDate}</p>
          <hr />
          <p>Room Charges: {formatMoney(receipt.subTotal)}</p>
          <p>Tax: {formatMoney(receipt.taxAmount)}</p>
          <p><strong>Total: {formatMoney(receipt.totalAmount)}</strong></p>
          <p>Paid: {formatMoney(receipt.amountPaid)} | Due: {formatMoney(receipt.dueAmount)}</p>
          <p>Status: {receipt.paymentStatus}</p>
          <p>Generated: {receipt.generatedAt}</p>
        </section>
      )}
    </main>
  )
}
