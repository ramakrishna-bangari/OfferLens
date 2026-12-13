const API_BASE = import.meta.env.VITE_API_URL || '';

function getSessionToken() {
  let token = localStorage.getItem('offerlens_session');
  if (!token) {
    token = crypto.randomUUID ? crypto.randomUUID() : `ol-${Date.now()}-${Math.random().toString(36).slice(2)}`;
    localStorage.setItem('offerlens_session', token);
  }
  return token;
}

async function parseResponse(res) {
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const err = await res.json();
      if (err?.message) message = err.message;
    } catch {
    }
    throw new Error(message);
  }
  if (res.status === 204) return null;
  return res.json();
}

export async function checkHealth() {
  const res = await fetch(`${API_BASE}/api/health`);
  return parseResponse(res);
}

export async function analyzeOffer({ file, offerText, companyName, companyWebsite, senderEmail }) {
  const token = getSessionToken();

  if (file) {
    const formData = new FormData();
    formData.append('file', file);
    if (companyName) formData.append('companyName', companyName);
    if (companyWebsite) formData.append('companyWebsite', companyWebsite);
    if (senderEmail) formData.append('senderEmail', senderEmail);

    const res = await fetch(`${API_BASE}/api/scans`, {
      method: 'POST',
      headers: { 'X-Session-Token': token },
      body: formData,
    });
    return parseResponse(res);
  }

  const res = await fetch(`${API_BASE}/api/scans/text`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Session-Token': token,
    },
    body: JSON.stringify({ offerText, companyName, companyWebsite, senderEmail }),
  });
  return parseResponse(res);
}

export async function listScans() {
  const res = await fetch(`${API_BASE}/api/scans`, {
    headers: { 'X-Session-Token': getSessionToken() },
  });
  return parseResponse(res);
}

export async function getScan(id) {
  const res = await fetch(`${API_BASE}/api/scans/${encodeURIComponent(id)}`, {
    headers: { 'X-Session-Token': getSessionToken() },
  });
  return parseResponse(res);
}

export async function deleteScan(id) {
  const res = await fetch(`${API_BASE}/api/scans/${encodeURIComponent(id)}`, {
    method: 'DELETE',
    headers: { 'X-Session-Token': getSessionToken() },
  });
  return parseResponse(res);
}
