const FoodFusion = (() => {
  const TOKEN_KEY = 'foodfusion_token';
  const USER_KEY = 'foodfusion_user';
  const GUEST_CART_KEY = 'foodfusion_guest_cart';

  const FALLBACK_SVG =
    'data:image/svg+xml;utf8,' +
    encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" width="600" height="400" viewBox="0 0 600 400">
        <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FFF2F3"/><stop offset="100%" stop-color="#FFE1E4"/></linearGradient></defs>
        <rect width="600" height="400" fill="url(#g)"/>
        <circle cx="300" cy="175" r="56" fill="#EF4F5F" opacity="0.18"/>
        <text x="300" y="190" text-anchor="middle" font-family="sans-serif" font-size="44">🍽️</text>
        <text x="300" y="260" text-anchor="middle" font-family="sans-serif" font-size="22" font-weight="700" fill="#E23744">Food Fusion Kitchen</text>
      </svg>`
    );

  function getToken() {
    return localStorage.getItem(TOKEN_KEY);
  }

  function getUser() {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setAuth(token, user) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    updateAuthNav();
    refreshCartBadge();
    showToast('Signed out from Food Fusion');
    if (['/checkout.html', '/orders.html', '/profile.html', '/admin.html'].includes(window.location.pathname)) {
      window.location.href = '/';
    } else {
      window.location.reload();
    }
  }

  async function apiFetch(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    const token = getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    const res = await fetch(url, { ...options, headers });
    const text = await res.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = { error: text };
    }
    if (!res.ok) {
      const err = new Error(data?.error || data?.message || `Request failed (${res.status})`);
      err.status = res.status;
      err.data = data;
      throw err;
    }
    return data;
  }

  function imgProps(url, alt = '') {
    const safeUrl = url || FALLBACK_SVG;
    return `src="${escapeHtml(safeUrl)}" alt="${escapeHtml(alt)}" onerror="this.onerror=null;this.src='${FALLBACK_SVG}'"`;
  }

  function escapeHtml(str) {
    if (str == null) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function showToast(message, type = 'default') {
    let container = document.getElementById('foodfusion-toasts');
    if (!container) {
      container = document.createElement('div');
      container.id = 'foodfusion-toasts';
      container.className = 'toast-container';
      document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 3400);
  }

  // --- Guest Cart Helpers (synced to backend when logged in) ---
  function getGuestCart() {
    try {
      return JSON.parse(localStorage.getItem(GUEST_CART_KEY) || 'null') || {
        restaurantId: null, restaurantName: null, items: []
      };
    } catch {
      return { restaurantId: null, restaurantName: null, items: [] };
    }
  }

  function saveGuestCart(cart) {
    localStorage.setItem(GUEST_CART_KEY, JSON.stringify(cart));
  }

  async function getCartData() {
    if (getToken()) {
      try {
        return await apiFetch('/api/cart');
      } catch (e) {
        if (e.status === 401) {
          localStorage.removeItem(TOKEN_KEY);
          localStorage.removeItem(USER_KEY);
        }
      }
    }
    const g = getGuestCart();
    const subtotal = g.items.reduce((s, i) => s + i.price * i.quantity, 0);
    const deliveryFee = subtotal === 0 ? 0 : (subtotal >= 299 ? 0 : 35);
    const platformFee = subtotal === 0 ? 0 : 8;
    const taxAmount = Math.round(subtotal * 0.05 * 100) / 100;
    const grandTotal = Math.round((subtotal + deliveryFee + platformFee + taxAmount) * 100) / 100;
    return {
      restaurantId: g.restaurantId,
      restaurantName: g.restaurantName,
      items: g.items,
      subtotal,
      deliveryFee,
      platformFee,
      taxAmount,
      grandTotal,
      totalQuantity: g.items.reduce((s, i) => s + i.quantity, 0)
    };
  }

  async function mutateCart(item, newQty, replaceExistingRestaurant = false) {
    if (getToken()) {
      const updated = await apiFetch('/api/cart/mutate', {
        method: 'POST',
        body: JSON.stringify({
          menuItemId: item.id || item.menuItemId,
          quantity: newQty,
          replaceExistingRestaurant
        })
      });
      await refreshCartBadge(updated);
      return updated;
    }

    const g = getGuestCart();
    const menuItemId = item.id || item.menuItemId;
    if (g.restaurantId && g.restaurantId !== item.restaurantId && newQty > 0) {
      if (!replaceExistingRestaurant) {
        const err = new Error(`Your cart has items from ${g.restaurantName}. Clear cart to order from ${item.restaurantName}?`);
        err.status = 409;
        throw err;
      }
      g.items = [];
    }

    if (newQty <= 0) {
      g.items = g.items.filter(i => i.menuItemId !== menuItemId);
      if (g.items.length === 0) {
        g.restaurantId = null;
        g.restaurantName = null;
      }
    } else {
      g.restaurantId = item.restaurantId;
      g.restaurantName = item.restaurantName;
      const existing = g.items.find(i => i.menuItemId === menuItemId);
      if (existing) {
        existing.quantity = newQty;
      } else {
        g.items.push({
          menuItemId,
          name: item.name,
          price: item.price,
          quantity: newQty,
          veg: item.veg,
          imageUrl: item.imageUrl,
          restaurantId: item.restaurantId,
          restaurantName: item.restaurantName
        });
      }
    }
    saveGuestCart(g);
    const cartData = await getCartData();
    await refreshCartBadge(cartData);
    return cartData;
  }

  async function syncGuestCartOnLogin() {
    const g = getGuestCart();
    if (g.items && g.items.length > 0) {
      await apiFetch('/api/cart/sync', {
        method: 'POST',
        body: JSON.stringify({
          items: g.items.map(i => ({ menuItemId: i.menuItemId, quantity: i.quantity }))
        })
      });
      localStorage.removeItem(GUEST_CART_KEY);
    }
  }

  async function refreshCartBadge(cachedCart = null) {
    const cart = cachedCart || await getCartData();
    const badges = document.querySelectorAll('.js-cart-count');
    badges.forEach(b => { b.textContent = cart.totalQuantity || 0; });
    return cart;
  }

  // --- Shared Auth Modal + Cart Drawer Injection ---
  function injectSharedUI() {
    if (!document.getElementById('foodfusion-auth-modal')) {
      document.body.insertAdjacentHTML('beforeend', `
        <div id="foodfusion-auth-modal" class="modal-backdrop">
          <div class="modal-card">
            <button class="modal-close" onclick="FoodFusion.closeAuthModal()">&times;</button>
            <div style="display:flex;gap:16px;margin-bottom:18px;border-bottom:1px solid var(--border);padding-bottom:10px;">
              <button id="tab-login-btn" class="btn-outline" style="border:none;font-weight:800;color:var(--foodfusion-red-dark);" onclick="FoodFusion.switchAuthTab('login')">Sign In</button>
              <button id="tab-register-btn" class="btn-outline" style="border:none;color:var(--text-secondary);" onclick="FoodFusion.switchAuthTab('register')">Create Account</button>
            </div>

            <form id="foodfusion-login-form">
              <div class="form-group">
                <label>Email Address</label>
                <input type="email" id="login-email" class="form-control" placeholder="you@example.com" required />
              </div>
              <div class="form-group">
                <label>Password</label>
                <input type="password" id="login-password" class="form-control" placeholder="••••••••" required />
              </div>
              <button type="submit" class="btn-primary" style="width:100%;">Sign In to Food Fusion</button>

              <div style="margin-top:14px;padding-top:12px;border-top:1px dashed var(--border);font-size:12px;color:var(--text-secondary);">
                <div style="margin-bottom:6px;font-weight:700;">Quick Demo Accounts:</div>
                <div style="display:flex;gap:8px;">
                  <button type="button" class="btn-outline" style="flex:1;padding:6px;font-size:12px;" onclick="FoodFusion.fillDemo('user@foodfusion.com','user123')">Demo Customer</button>
                  <button type="button" class="btn-outline" style="flex:1;padding:6px;font-size:12px;" onclick="FoodFusion.fillDemo('admin@foodfusion.com','admin123')">Demo Partner Admin</button>
                </div>
              </div>
            </form>

            <form id="foodfusion-register-form" style="display:none;">
              <div class="form-group">
                <label>Full Name</label>
                <input type="text" id="reg-name" class="form-control" placeholder="Sakshi Dwivedi" required />
              </div>
              <div class="form-group">
                <label>Email Address</label>
                <input type="email" id="reg-email" class="form-control" placeholder="sakshi@example.com" required />
              </div>
              <div class="form-group">
                <label>Phone Number</label>
                <input type="text" id="reg-phone" class="form-control" placeholder="+91 98765 43210" />
              </div>
              <div class="form-group">
                <label>Password (min 6 chars)</label>
                <input type="password" id="reg-password" class="form-control" minlength="6" required />
              </div>
              <button type="submit" class="btn-primary" style="width:100%;">Create Food Fusion Account (₹500 Bonus!)</button>
            </form>
          </div>
        </div>

        <div id="foodfusion-cart-drawer" class="drawer-backdrop" onclick="if(event.target===this) FoodFusion.closeCartDrawer()">
          <div class="cart-drawer">
            <div class="cart-drawer-header">
              <div>
                <h3 style="font-size:18px;font-weight:800;">Your Cart</h3>
                <div id="drawer-rest-name" style="font-size:13px;color:var(--text-secondary);"></div>
              </div>
              <button class="modal-close" style="position:static;" onclick="FoodFusion.closeCartDrawer()">&times;</button>
            </div>
            <div id="drawer-cart-items" class="cart-drawer-body"></div>
            <div id="drawer-cart-footer" class="cart-drawer-footer"></div>
          </div>
        </div>
      `);

      document.getElementById('foodfusion-login-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          const email = document.getElementById('login-email').value;
          const password = document.getElementById('login-password').value;
          const res = await apiFetch('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ email, password })
          });
          setAuth(res.token, res.user);
          await syncGuestCartOnLogin();
          closeAuthModal();
          updateAuthNav();
          await refreshCartBadge();
          showToast(`Welcome back, ${res.user.name}!`, 'success');
          if (typeof window.onFoodFusionAuthChange === 'function') window.onFoodFusionAuthChange(res.user);
        } catch (err) {
          showToast(err.message, 'error');
        }
      });

      document.getElementById('foodfusion-register-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          const payload = {
            name: document.getElementById('reg-name').value,
            email: document.getElementById('reg-email').value,
            phone: document.getElementById('reg-phone').value,
            password: document.getElementById('reg-password').value
          };
          const res = await apiFetch('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify(payload)
          });
          setAuth(res.token, res.user);
          await syncGuestCartOnLogin();
          closeAuthModal();
          updateAuthNav();
          await refreshCartBadge();
          showToast('Account created! ₹500 added to Food Fusion Wallet.', 'success');
          if (typeof window.onFoodFusionAuthChange === 'function') window.onFoodFusionAuthChange(res.user);
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    }
  }

  function openAuthModal(tab = 'login') {
    injectSharedUI();
    switchAuthTab(tab);
    document.getElementById('foodfusion-auth-modal').classList.add('open');
  }

  function closeAuthModal() {
    document.getElementById('foodfusion-auth-modal')?.classList.remove('open');
  }

  function switchAuthTab(tab) {
    const isLogin = tab === 'login';
    document.getElementById('foodfusion-login-form').style.display = isLogin ? 'block' : 'none';
    document.getElementById('foodfusion-register-form').style.display = isLogin ? 'none' : 'block';
    document.getElementById('tab-login-btn').style.color = isLogin ? 'var(--foodfusion-red-dark)' : 'var(--text-secondary)';
    document.getElementById('tab-login-btn').style.fontWeight = isLogin ? '800' : '600';
    document.getElementById('tab-register-btn').style.color = !isLogin ? 'var(--foodfusion-red-dark)' : 'var(--text-secondary)';
    document.getElementById('tab-register-btn').style.fontWeight = !isLogin ? '800' : '600';
  }

  function fillDemo(email, password) {
    document.getElementById('login-email').value = email;
    document.getElementById('login-password').value = password;
  }

  async function openCartDrawer() {
    injectSharedUI();
    document.getElementById('foodfusion-cart-drawer').classList.add('open');
    await renderCartDrawer();
  }

  function closeCartDrawer() {
    document.getElementById('foodfusion-cart-drawer')?.classList.remove('open');
  }

  async function renderCartDrawer() {
    const cart = await getCartData();
    const body = document.getElementById('drawer-cart-items');
    const footer = document.getElementById('drawer-cart-footer');
    const restLabel = document.getElementById('drawer-rest-name');

    if (!cart.items || cart.items.length === 0) {
      restLabel.textContent = '';
      body.innerHTML = `
        <div style="text-align:center;padding:56px 16px;">
          <div style="font-size:48px;margin-bottom:10px;">🛒</div>
          <h4 style="font-size:18px;font-weight:700;margin-bottom:6px;">Your Food Fusion cart is empty</h4>
          <p style="font-size:14px;color:var(--text-secondary);margin-bottom:18px;">Good food is always cooking! Go ahead and explore top restaurants.</p>
          <a href="/" class="btn-primary" style="display:inline-block;">Explore Restaurants</a>
        </div>`;
      footer.innerHTML = '';
      return;
    }

    restLabel.innerHTML = `Ordering from <a href="/restaurant.html?id=${cart.restaurantId}" style="color:var(--foodfusion-red-dark);font-weight:700;">${escapeHtml(cart.restaurantName)}</a>`;
    body.innerHTML = cart.items.map(item => `
      <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 0;border-bottom:1px solid #F0F0F0;">
        <div style="display:flex;align-items:center;gap:10px;flex:1;">
          <span class="veg-mark ${item.veg ? '' : 'nonveg'}"></span>
          <div>
            <div style="font-size:14px;font-weight:600;">${escapeHtml(item.name)}</div>
            <div style="font-size:13px;color:var(--text-secondary);">₹${item.price}</div>
          </div>
        </div>
        <div class="qty-stepper">
          <button onclick="FoodFusion.drawerAdjust(${item.menuItemId}, ${item.quantity - 1}, ${item.restaurantId}, '${escapeHtml(item.restaurantName)}')">−</button>
          <span>${item.quantity}</span>
          <button onclick="FoodFusion.drawerAdjust(${item.menuItemId}, ${item.quantity + 1}, ${item.restaurantId}, '${escapeHtml(item.restaurantName)}')">+</button>
        </div>
        <div style="font-weight:700;font-size:14px;min-width:54px;text-align:right;">₹${Math.round(item.price * item.quantity)}</div>
      </div>
    `).join('');

    footer.innerHTML = `
      <div class="bill-row"><span>Item Subtotal</span><span>₹${cart.subtotal.toFixed(2)}</span></div>
      <div class="bill-row"><span>Delivery Fee</span><span>${cart.deliveryFee === 0 ? '<strong style="color:var(--foodfusion-green);">FREE</strong>' : '₹' + cart.deliveryFee}</span></div>
      <div class="bill-row"><span>Platform Fee &amp; GST (5%)</span><span>₹${(cart.platformFee + cart.taxAmount).toFixed(2)}</span></div>
      <div class="bill-row total"><span>To Pay</span><span>₹${cart.grandTotal.toFixed(2)}</span></div>
      <button class="btn-primary" style="width:100%;margin-top:10px;" onclick="FoodFusion.goToCheckout()">Proceed to Checkout →</button>
    `;
  }

  async function drawerAdjust(menuItemId, newQty, restaurantId, restaurantName) {
    await mutateCart({ menuItemId, restaurantId, restaurantName }, newQty, true);
    await renderCartDrawer();
    if (typeof window.onFoodFusionCartUpdate === 'function') window.onFoodFusionCartUpdate();
  }

  function goToCheckout() {
    if (!getToken()) {
      closeCartDrawer();
      openAuthModal('login');
      showToast('Sign in to complete your order');
      return;
    }
    window.location.href = '/checkout.html';
  }

  function updateAuthNav() {
    const slot = document.getElementById('nav-auth-slot');
    if (!slot) return;
    const user = getUser();
    if (!user) {
      slot.innerHTML = `
        <button class="nav-link" style="background:none;border:none;color:inherit;" onclick="FoodFusion.openAuthModal('login')">Log in</button>
        <button class="nav-link" style="background:none;border:none;color:inherit;" onclick="FoodFusion.openAuthModal('register')">Sign up</button>
      `;
    } else {
      const adminLink = user.role === 'ADMIN'
        ? `<a href="/admin.html" class="nav-link">Partner Admin</a>`
        : '';
      const goldTag = user.goldMember ? `<span class="gold-pill" style="margin-left:4px;">👑 GOLD</span>` : '';
      slot.innerHTML = `
        <a href="/orders.html" class="nav-link">Orders &amp; Bookings</a>
        ${adminLink}
        <a href="/profile.html" class="nav-link" style="font-weight:700;">👤 ${escapeHtml(user.name.split(' ')[0])}${goldTag}</a>
        <button class="nav-link" style="background:none;border:none;color:inherit;" onclick="FoodFusion.logout()">Logout</button>
      `;
    }
  }

  function renderStandardNavbar(activePage = '') {
    const navEl = document.getElementById('standard-navbar');
    if (!navEl) return;
    navEl.innerHTML = `
      <header class="navbar">
        <div class="container navbar-inner">
          <a href="/" class="brand-logo">Food Fusion <span class="brand-badge">FOOD</span></a>
          <div class="nav-links">
            <a href="/" class="nav-link" style="${activePage === 'home' ? 'color:var(--foodfusion-red-dark);font-weight:700;' : ''}">Explore</a>
            <div id="nav-auth-slot" style="display:flex;align-items:center;gap:8px;"></div>
            <button class="cart-btn-nav" onclick="FoodFusion.openCartDrawer()">
              🛒 Cart <span class="cart-count-pill js-cart-count">0</span>
            </button>
          </div>
        </div>
      </header>
    `;
  }

  function initCommon(activePage = '') {
    injectSharedUI();
    renderStandardNavbar(activePage);
    updateAuthNav();
    refreshCartBadge();
  }

  return {
    apiFetch,
    getToken,
    getUser,
    logout,
    imgProps,
    escapeHtml,
    showToast,
    getCartData,
    mutateCart,
    refreshCartBadge,
    openAuthModal,
    closeAuthModal,
    switchAuthTab,
    fillDemo,
    openCartDrawer,
    closeCartDrawer,
    drawerAdjust,
    goToCheckout,
    updateAuthNav,
    initCommon,
    FALLBACK_SVG
  };
})();
