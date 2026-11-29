async function request(path, options = {}) {
  const response = await fetch(path, {
    headers: { 'Content-Type': 'application/json', ...options.headers },
    ...options,
  });
  if (!response.ok) {
    const body = await response.text();
    throw new Error(body || `Request failed (${response.status})`);
  }
  if (response.status === 204) return null;
  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

export const appointmentApi = {
  listAppointments: () => request('/api/appointments'),
  updateStatus: (id, status) =>
    request(`/api/appointments/${id}/status?status=${encodeURIComponent(status)}`, { method: 'PATCH' }),
  deleteAppointment: (id) => request(`/api/appointments/${id}`, { method: 'DELETE' }),
};
