const API_BASE = '/api/v1';

const TokenStore = {
    getAccessToken: () => localStorage.getItem('ih_access_token'),
    getRefreshToken: () => localStorage.getItem('ih_refresh_token'),
    getUser: () => {
        const raw = localStorage.getItem('ih_user');
        return raw ? JSON.parse(raw) : null;
    },
    saveSession: (authData) => {
        localStorage.setItem('ih_access_token', authData.accessToken);
        localStorage.setItem('ih_refresh_token', authData.refreshToken);
        localStorage.setItem('ih_user', JSON.stringify(authData.user));
    },
    clear: () => {
        localStorage.removeItem('ih_access_token');
        localStorage.removeItem('ih_refresh_token');
        localStorage.removeItem('ih_user');
    }
};

async function tryRefreshToken() {
    const refreshToken = TokenStore.getRefreshToken();
    if (!refreshToken) return false;
    try {
        const res = await fetch(`${API_BASE}/auth/refresh`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ refreshToken })
        });
        if (!res.ok) {
            TokenStore.clear();
            return false;
        }
        const payload = await res.json();
        if (payload.success && payload.data) {
            TokenStore.saveSession(payload.data);
            return true;
        }
        return false;
    } catch {
        return false;
    }
}

async function apiRequest(path, options = {}, retryOn401 = true) {
    const headers = { ...(options.headers || {}) };
    if (!(options.body instanceof FormData) && !headers['Content-Type']) {
        headers['Content-Type'] = 'application/json';
    }
    const token = TokenStore.getAccessToken();
    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }

    const response = await fetch(`${API_BASE}${path}`, { ...options, headers });

    if (response.status === 401 && retryOn401 && TokenStore.getRefreshToken()) {
        const refreshed = await tryRefreshToken();
        if (refreshed) {
            return apiRequest(path, options, false);
        }
    }

    const text = await response.text();
    const json = text ? JSON.parse(text) : {};

    if (!response.ok) {
        const err = new Error(json.message || `Request failed (${response.status})`);
        err.status = response.status;
        err.fieldErrors = json.fieldErrors || null;
        throw err;
    }
    return json;
}
