/**
 * Shared API helper, auth guard, toast notifications, confirm modal, and XSS escaping.
 */
const EE = {
    async request(url, options = {}) {
        const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
        const cfg = {
            method: options.method || 'GET',
            headers,
            credentials: 'same-origin'
        };
        if (options.body !== undefined) {
            cfg.body = typeof options.body === 'string' ? options.body : JSON.stringify(options.body);
        }
        const res = await fetch(url, cfg);
        const contentType = res.headers.get('content-type') || '';
        const data = contentType.includes('application/json') ? await res.json() : null;

        if (!res.ok) {
            const msg = (data && data.message) ? data.message : `Request failed (${res.status})`;
            const err = new Error(msg);
            err.status = res.status;
            err.data = data;
            throw err;
        }
        return data;
    },

    get(url) { return this.request(url); },
    post(url, body) { return this.request(url, { method: 'POST', body }); },
    put(url, body) { return this.request(url, { method: 'PUT', body }); },
    patch(url, body) { return this.request(url, { method: 'PATCH', body }); },
    del(url) { return this.request(url, { method: 'DELETE' }); },

    escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    },

    formatDateTime(iso) {
        if (!iso) return '—';
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return iso;
        return d.toLocaleString([], { year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
    },

    toInputDateTime(iso) {
        if (!iso) return '';
        return iso.substring(0, 16);
    },

    toast(message, type = 'success') {
        let wrap = document.getElementById('eeToastWrap');
        if (!wrap) {
            wrap = document.createElement('div');
            wrap.id = 'eeToastWrap';
            wrap.className = 'ee-toast-container';
            document.body.appendChild(wrap);
        }
        const colors = {
            success: 'bg-success text-white',
            danger: 'bg-danger text-white',
            warning: 'bg-warning text-dark',
            info: 'bg-primary text-white'
        };
        const icons = {
            success: 'bi-check-circle-fill',
            danger: 'bi-exclamation-triangle-fill',
            warning: 'bi-exclamation-circle-fill',
            info: 'bi-info-circle-fill'
        };
        const el = document.createElement('div');
        el.className = `toast show align-items-center border-0 shadow ${colors[type] || colors.info}`;
        el.innerHTML = `<div class="d-flex align-items-center px-3 py-2 gap-2">
            <i class="bi ${icons[type] || icons.info}"></i>
            <div class="small fw-semibold flex-grow-1">${this.escapeHtml(message)}</div>
            <button type="button" class="btn-close ${type === 'warning' ? '' : 'btn-close-white'} ms-2" aria-label="Close"></button>
        </div>`;
        el.querySelector('button').onclick = () => el.remove();
        wrap.appendChild(el);
        setTimeout(() => el.remove(), 4200);
    },

    confirm(title, bodyText, confirmLabel = 'Confirm', confirmClass = 'btn-danger') {
        return new Promise((resolve) => {
            let modalEl = document.getElementById('eeConfirmModal');
            if (!modalEl) {
                modalEl = document.createElement('div');
                modalEl.id = 'eeConfirmModal';
                modalEl.className = 'modal fade';
                modalEl.tabIndex = -1;
                modalEl.innerHTML = `
                <div class="modal-dialog modal-dialog-centered">
                  <div class="modal-content border-0 shadow-lg">
                    <div class="modal-header border-bottom">
                      <h5 class="modal-title fw-bold" id="eeConfirmTitle"></h5>
                      <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                    </div>
                    <div class="modal-body text-secondary" id="eeConfirmBody"></div>
                    <div class="modal-footer border-top">
                      <button type="button" class="btn btn-light border" data-bs-dismiss="modal">Cancel</button>
                      <button type="button" class="btn" id="eeConfirmOk"></button>
                    </div>
                  </div>
                </div>`;
                document.body.appendChild(modalEl);
            }
            document.getElementById('eeConfirmTitle').textContent = title;
            document.getElementById('eeConfirmBody').textContent = bodyText;
            const okBtn = document.getElementById('eeConfirmOk');
            okBtn.className = `btn ${confirmClass}`;
            okBtn.textContent = confirmLabel;

            const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
            let decided = false;
            okBtn.onclick = () => { decided = true; modal.hide(); resolve(true); };
            modalEl.addEventListener('hidden.bs.modal', () => { if (!decided) resolve(false); }, { once: true });
            modal.show();
        });
    },

    async requireAuth(allowedRoles = []) {
        try {
            const user = await this.get('/api/auth/me');
            if (allowedRoles.length > 0 && !user.roles.some(r => allowedRoles.includes(r))) {
                this.toast('Access denied for your role.', 'danger');
                this.redirectByRole(user.roles);
                return null;
            }
            const nameEl = document.getElementById('sidebarUserName');
            const emailEl = document.getElementById('sidebarUserEmail');
            if (nameEl) nameEl.textContent = user.fullName;
            if (emailEl) emailEl.textContent = user.email;
            return user;
        } catch (err) {
            window.location.href = '/login.html';
            return null;
        }
    },

    redirectByRole(roles = []) {
        if (roles.includes('ROLE_ADMIN')) window.location.href = '/admin/dashboard.html';
        else if (roles.includes('ROLE_TEACHER')) window.location.href = '/teacher/dashboard.html';
        else window.location.href = '/student/dashboard.html';
    },

    async logout() {
        try { await this.post('/api/auth/logout'); } catch (_) {}
        window.location.href = '/login.html';
    },

    toggleSidebar() {
        const sb = document.getElementById('appSidebar');
        const bd = document.getElementById('mobileBackdrop');
        if (sb && bd) {
            sb.classList.toggle('open');
            bd.classList.toggle('show');
        }
    },

    gradeBadge(grade) {
        const map = { 'A+': 'badge-soft-success', 'A': 'badge-soft-success', 'B+': 'badge-soft-primary', 'B': 'badge-soft-primary', 'C': 'badge-soft-warning', 'D': 'badge-soft-warning', 'F': 'badge-soft-danger' };
        return `<span class="badge rounded-pill ${map[grade] || 'badge-soft-slate'} px-2 py-1">${this.escapeHtml(grade || '—')}</span>`;
    }
};
