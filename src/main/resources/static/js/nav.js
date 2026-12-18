function getDashboardPath(user) {
    if (!user || !user.roles) return '/pages/login.html';
    if (user.roles.includes('ROLE_ADMIN')) return '/pages/admin-dashboard.html';
    if (user.roles.includes('ROLE_RECRUITER')) return '/pages/recruiter-dashboard.html';
    return '/pages/candidate-dashboard.html';
}

function getRoleBadgeLabel(user) {
    if (!user || !user.roles) return 'XAI';
    if (user.roles.includes('ROLE_ADMIN')) return 'Admin';
    if (user.roles.includes('ROLE_RECRUITER')) return 'Recruiter';
    return 'Candidate';
}

async function renderUnifiedNavbar(activeKey) {
    const navEl = document.getElementById('appNavbar');
    if (!navEl) return;

    const user = typeof TokenStore !== 'undefined' ? TokenStore.getUser() : null;
    const isLoggedIn = Boolean(user && TokenStore.getAccessToken());
    const dashUrl = getDashboardPath(user);
    const badgeLabel = getRoleBadgeLabel(user);

    navEl.className = 'ih-navbar d-flex justify-content-between align-items-center flex-wrap gap-2';
    navEl.innerHTML = `
        <div class="d-flex align-items-center gap-3 flex-wrap">
            <a href="/" class="ih-brand">
                <span class="ih-brand-icon">IH</span>
                <span>IntelliHire</span>
                <span class="ih-brand-badge">${badgeLabel}</span>
            </a>
            <div class="ih-nav-pills">
                <a href="/" class="ih-nav-pill ${activeKey === 'home' ? 'active' : ''}">Home</a>
                <a href="/pages/jobs.html" class="ih-nav-pill ${activeKey === 'jobs' ? 'active' : ''}">Browse Jobs</a>
                ${isLoggedIn ? `<a href="${dashUrl}" class="ih-nav-pill ${activeKey === 'dashboard' ? 'active' : ''}">Workspace</a>` : ''}
                ${isLoggedIn ? `<a href="/pages/settings.html" class="ih-nav-pill ${activeKey === 'settings' ? 'active' : ''}">Settings</a>` : ''}
                <a href="/swagger-ui.html" class="ih-nav-pill">API Docs</a>
            </div>
        </div>
        <div class="d-flex align-items-center gap-2">
            ${isLoggedIn ? `
                <a href="${dashUrl}#notificationsList" class="btn btn-sm btn-ih-ghost position-relative" title="Notifications">
                    Alerts <span id="navUnreadBadge" class="badge bg-danger ms-1 d-none">0</span>
                </a>
                <span class="small text-muted d-none d-lg-inline ms-1 fw-medium">${escapeHtml(user.fullName)}</span>
                <button type="button" id="navLogoutBtn" class="btn btn-sm btn-ih-ghost">Sign Out</button>
            ` : `
                <a href="/pages/login.html" class="btn btn-sm btn-ih-ghost">Sign In</a>
                <a href="/pages/register.html" class="btn btn-sm btn-ih-primary px-3">Get Started</a>
            `}
        </div>
    `;

    const logoutBtn = document.getElementById('navLogoutBtn');
    if (logoutBtn && typeof logoutUser === 'function') {
        logoutBtn.addEventListener('click', logoutUser);
    }

    if (isLoggedIn && typeof apiRequest === 'function') {
        try {
            const res = await apiRequest('/notifications?size=10');
            const unread = (res.data?.content || []).filter(n => !n.read).length;
            const badge = document.getElementById('navUnreadBadge');
            if (badge && unread > 0) {
                badge.textContent = unread;
                badge.classList.remove('d-none');
            }
        } catch {
            // Non-blocking badge fetch
        }
    }
}
