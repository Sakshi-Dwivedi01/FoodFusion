const ProfilePage = (() => {
  async function init() {
    FoodFusion.initCommon('profile');
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      document.getElementById('profile-content').innerHTML = `
        <div class="card" style="text-align:center;padding:48px;">
          <h3>Sign in to view your Food Fusion profile, wallet, and saved restaurants</h3>
          <button class="btn-primary" style="margin-top:14px;" onclick="FoodFusion.openAuthModal('login')">Sign In</button>
        </div>`;
      window.onFoodFusionAuthChange = loadAll;
      return;
    }
    await loadAll();
  }

  async function loadAll() {
    const root = document.getElementById('profile-content');
    try {
      const [me, addresses, favorites] = await Promise.all([
        FoodFusion.apiFetch('/api/auth/me'),
        FoodFusion.apiFetch('/api/user/addresses'),
        FoodFusion.apiFetch('/api/user/favorites')
      ]);

      localStorage.setItem('foodfusion_user', JSON.stringify(me));
      FoodFusion.updateAuthNav();

      root.innerHTML = `
        <div class="two-col-layout" style="margin-top:0;">
          <div style="display:flex;flex-direction:column;gap:20px;">
            <!-- Profile Card -->
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px;flex-wrap:wrap;gap:12px;">
                <div>
                  <h2 style="font-size:20px;font-weight:800;">${FoodFusion.escapeHtml(me.name)} ${me.goldMember ? '<span class="gold-pill">👑 GOLD</span>' : ''}</h2>
                  <div style="font-size:13px;color:var(--text-secondary);">${FoodFusion.escapeHtml(me.email)} · Role: ${me.role}</div>
                </div>
                <div style="background:var(--foodfusion-green-soft);color:var(--foodfusion-green);padding:10px 16px;border-radius:12px;text-align:right;">
                  <div style="font-size:11px;font-weight:700;text-transform:uppercase;">Food Fusion Wallet</div>
                  <div style="font-size:20px;font-weight:800;">₹${me.walletBalance.toFixed(2)}</div>
                </div>
              </div>
              <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:16px;padding-bottom:14px;border-bottom:1px dashed var(--border);align-items:center;">
                <span style="font-size:13px;font-weight:700;color:var(--text-secondary);">Quick Wallet Top-up:</span>
                <button type="button" class="btn-outline" style="padding:5px 10px;font-size:12px;" onclick="ProfilePage.topUp(500)">+ ₹500</button>
                <button type="button" class="btn-outline" style="padding:5px 10px;font-size:12px;" onclick="ProfilePage.topUp(1000)">+ ₹1,000</button>
                <button type="button" class="btn-outline" style="padding:5px 10px;font-size:12px;" onclick="ProfilePage.topUp(2000)">+ ₹2,000</button>
                ${!me.goldMember
                  ? `<button type="button" class="btn-primary" style="margin-left:auto;background:linear-gradient(135deg,#F59E0B,#D97706);color:#18181B;padding:6px 12px;font-size:12px;" onclick="ProfilePage.activateGold()">👑 Join Food Fusion Gold (₹199)</button>`
                  : `<span style="margin-left:auto;font-size:12px;color:#B45309;font-weight:700;">👑 Gold Active until ${new Date(me.goldExpiresAt).toLocaleDateString()}</span>`}
              </div>
              <form id="profile-form">
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                  <div class="form-group">
                    <label>Full Name</label>
                    <input type="text" id="prof-name" class="form-control" value="${FoodFusion.escapeHtml(me.name)}" required />
                  </div>
                  <div class="form-group">
                    <label>Phone</label>
                    <input type="text" id="prof-phone" class="form-control" value="${FoodFusion.escapeHtml(me.phone || '')}" />
                  </div>
                </div>
                <button type="submit" class="btn-primary">Update Profile</button>
              </form>
            </div>

            <!-- Saved Addresses -->
            <div class="card">
              <h3 style="font-size:18px;font-weight:800;margin-bottom:12px;">Saved Delivery Addresses</h3>
              <div style="display:flex;flex-direction:column;gap:10px;margin-bottom:16px;">
                ${addresses.length === 0 ? '<p style="color:var(--text-secondary);font-size:14px;">No addresses saved yet.</p>' : addresses.map(a => `
                  <div style="display:flex;justify-content:space-between;align-items:center;padding:12px;border:1px solid var(--border);border-radius:10px;">
                    <div>
                      <strong>${FoodFusion.escapeHtml(a.label)}</strong> ${a.isDefault ? '<span class="status-pill status-DELIVERED">Default</span>' : ''}
                      <div style="font-size:13px;color:var(--text-secondary);margin-top:2px;">${FoodFusion.escapeHtml(a.formatted)}</div>
                    </div>
                    <button class="btn-outline" style="padding:5px 10px;font-size:12px;color:#DC2626;" onclick="ProfilePage.deleteAddr(${a.id})">Delete</button>
                  </div>
                `).join('')}
              </div>

              <form id="prof-addr-form" style="padding-top:14px;border-top:1px dashed var(--border);">
                <h4 style="font-size:14px;font-weight:700;margin-bottom:10px;">Add New Address</h4>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
                  <div class="form-group">
                    <label>Label</label>
                    <select id="p-addr-label" class="form-control">
                      <option value="Home">Home</option>
                      <option value="Work">Work</option>
                      <option value="Other">Other</option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label>Pincode</label>
                    <input type="text" id="p-addr-pin" class="form-control" required />
                  </div>
                </div>
                <div class="form-group">
                  <label>Street / Flat</label>
                  <input type="text" id="p-addr-street" class="form-control" required />
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
                  <div class="form-group">
                    <label>Landmark</label>
                    <input type="text" id="p-addr-landmark" class="form-control" />
                  </div>
                  <div class="form-group">
                    <label>City</label>
                    <input type="text" id="p-addr-city" class="form-control" value="Bengaluru" required />
                  </div>
                </div>
                <button type="submit" class="btn-outline">Save Address</button>
              </form>
            </div>
          </div>

          <!-- Favorites -->
          <div class="card">
            <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">Bookmarked Restaurants (${favorites.length})</h3>
            ${favorites.length === 0
              ? `<p style="font-size:14px;color:var(--text-secondary);">Tap the ♥ icon on any restaurant to save it here for quick ordering!</p>`
              : `<div style="display:flex;flex-direction:column;gap:12px;">
                  ${favorites.map(r => `
                    <a href="/restaurant.html?id=${r.id}" style="display:flex;gap:12px;align-items:center;padding:10px;border:1px solid var(--border);border-radius:10px;">
                      <img ${FoodFusion.imgProps(r.imageUrl, r.name)} style="width:64px;height:64px;border-radius:8px;object-fit:cover;" />
                      <div style="flex:1;">
                        <div style="font-weight:700;font-size:15px;">${FoodFusion.escapeHtml(r.name)}</div>
                        <div style="font-size:12px;color:var(--text-secondary);">${FoodFusion.escapeHtml(r.cuisines)}</div>
                        <div style="font-size:12px;color:var(--text-muted);">${FoodFusion.escapeHtml(r.locality)} · ${r.deliveryTimeMins} mins</div>
                      </div>
                      <span class="rating-badge">${r.rating} ★</span>
                    </a>
                  `).join('')}
                </div>`}
          </div>
        </div>
      `;

      document.getElementById('profile-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          await FoodFusion.apiFetch('/api/user/profile', {
            method: 'PUT',
            body: JSON.stringify({
              name: document.getElementById('prof-name').value,
              phone: document.getElementById('prof-phone').value
            })
          });
          FoodFusion.showToast('Profile updated!', 'success');
          loadAll();
        } catch (err) {
          FoodFusion.showToast(err.message, 'error');
        }
      });

      document.getElementById('prof-addr-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          await FoodFusion.apiFetch('/api/user/addresses', {
            method: 'POST',
            body: JSON.stringify({
              label: document.getElementById('p-addr-label').value,
              street: document.getElementById('p-addr-street').value,
              landmark: document.getElementById('p-addr-landmark').value,
              city: document.getElementById('p-addr-city').value,
              pincode: document.getElementById('p-addr-pin').value,
              isDefault: false
            })
          });
          FoodFusion.showToast('Address added!', 'success');
          loadAll();
        } catch (err) {
          FoodFusion.showToast(err.message, 'error');
        }
      });
    } catch (err) {
      root.innerHTML = `<div class="card" style="color:#DC2626;">${FoodFusion.escapeHtml(err.message)}</div>`;
    }
  }

  async function deleteAddr(id) {
    await FoodFusion.apiFetch(`/api/user/addresses/${id}`, { method: 'DELETE' });
    FoodFusion.showToast('Address deleted');
    loadAll();
  }

  async function topUp(amount) {
    try {
      await FoodFusion.apiFetch('/api/user/wallet/topup', {
        method: 'POST',
        body: JSON.stringify({ amount })
      });
      FoodFusion.showToast(`₹${amount} added to Food Fusion Wallet!`, 'success');
      loadAll();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  async function activateGold() {
    try {
      await FoodFusion.apiFetch('/api/user/gold/subscribe', { method: 'POST' });
      FoodFusion.showToast('Food Fusion Gold activated! Free delivery unlocked.', 'success');
      loadAll();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  return { init, deleteAddr, topUp, activateGold };
})();

document.addEventListener('DOMContentLoaded', ProfilePage.init);
