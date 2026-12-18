function redirectByRole(user) {
    if (!user || !user.roles) {
        window.location.href = '/pages/login.html';
        return;
    }
    if (user.roles.includes('ROLE_ADMIN')) {
        window.location.href = '/pages/admin-dashboard.html';
    } else if (user.roles.includes('ROLE_RECRUITER')) {
        window.location.href = '/pages/recruiter-dashboard.html';
    } else {
        window.location.href = '/pages/candidate-dashboard.html';
    }
}

function requireRole(expectedRole) {
    const user = TokenStore.getUser();
    const token = TokenStore.getAccessToken();
    if (!user || !token) {
        window.location.href = '/pages/login.html';
        return null;
    }
    if (expectedRole && !user.roles.includes(expectedRole)) {
        redirectByRole(user);
        return null;
    }
    return user;
}

async function logoutUser() {
    try {
        const refreshToken = TokenStore.getRefreshToken();
        await apiRequest('/auth/logout', {
            method: 'POST',
            body: JSON.stringify({ refreshToken })
        });
    } catch {
        // Proceed with local cleanup even if token already expired
    } finally {
        TokenStore.clear();
        window.location.href = '/pages/login.html';
    }
}

function showAlert(containerId, message, type = 'error') {
    const el = document.getElementById(containerId);
    if (el) {
        el.className = `ih-alert ${type === 'success' ? 'ih-alert-success' : 'ih-alert-error'}`;
        el.textContent = message;
        el.classList.remove('d-none');
    }
    showToast(message, type);
}

function showToast(message, type = 'info') {
    let container = document.getElementById('ihToastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'ihToastContainer';
        container.className = 'ih-toast-container';
        document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    toast.className = `ih-toast ${type === 'success' ? 'ih-toast-success' : type === 'error' ? 'ih-toast-error' : ''}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 3500);
}

function hideAlert(containerId) {
    const el = document.getElementById(containerId);
    if (el) el.classList.add('d-none');
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}
