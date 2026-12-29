const AdminPage = (() => {
  let activeTab = 'orders';
  let restaurants = [];
  let selectedRestId = null;

  async function init() {
    FoodFusion.initCommon('admin');
    window.onFoodFusionAuthChange = loadDashboard;
    await loadDashboard();
  }

  async function loadDashboard() {
    const root = document.getElementById('admin-root');
    const user = FoodFusion.getUser();
    if (!user || user.role !== 'ADMIN') {
      root.innerHTML = `
        <div class="card" style="text-align:center;padding:48px;">
          <div style="font-size:42px;margin-bottom:10px;">🔐</div>
          <h2 style="font-size:22px;font-weight:800;">Partner Admin Access Required</h2>
          <p style="color:var(--text-secondary);margin:8px 0 18px;">
            Sign in with the Partner Admin account (<strong>admin@foodfusion.com</strong> / <strong>admin123</strong>) to manage restaurants, menus, and live orders.
          </p>
          <button class="btn-primary" onclick="FoodFusion.openAuthModal('login'); FoodFusion.fillDemo('admin@foodfusion.com','admin123');">
            Sign In as Partner Admin
          </button>
        </div>`;
      return;
    }

    try {
      const [stats, allRests] = await Promise.all([
        FoodFusion.apiFetch('/api/admin/stats'),
        FoodFusion.apiFetch('/api/restaurants')
      ]);
      restaurants = allRests;
      if (!selectedRestId && restaurants.length > 0) selectedRestId = restaurants[0].id;

      root.innerHTML = `
        <div class="kpi-grid">
          <div class="kpi-card">
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;">Gross Revenue</div>
            <div class="kpi-val" style="color:var(--foodfusion-green);">₹${stats.totalRevenue.toFixed(0)}</div>
          </div>
          <div class="kpi-card">
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;">Total Orders</div>
            <div class="kpi-val">${stats.totalOrders}</div>
            <div style="font-size:12px;color:var(--text-secondary);">${stats.activeOrders} active · ${stats.deliveredOrders} delivered</div>
          </div>
          <div class="kpi-card">
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;">Restaurants &amp; Dishes</div>
            <div class="kpi-val">${stats.totalRestaurants} <span style="font-size:14px;font-weight:600;color:var(--text-secondary);">(${stats.totalMenuItems} dishes)</span></div>
          </div>
          <div class="kpi-card">
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;">Table Bookings</div>
            <div class="kpi-val">${stats.totalBookings || 0}</div>
          </div>
        </div>

        <div style="display:flex;gap:10px;margin-bottom:20px;flex-wrap:wrap;">
          <button class="filter-pill ${activeTab === 'orders' ? 'active' : ''}" onclick="AdminPage.switchTab('orders')">📦 Live Orders</button>
          <button class="filter-pill ${activeTab === 'bookings' ? 'active' : ''}" onclick="AdminPage.switchTab('bookings')">🍽️ Table Bookings</button>
          <button class="filter-pill ${activeTab === 'restaurants' ? 'active' : ''}" onclick="AdminPage.switchTab('restaurants')">🏪 Restaurants</button>
          <button class="filter-pill ${activeTab === 'menu' ? 'active' : ''}" onclick="AdminPage.switchTab('menu')">🍛 Menu Manager</button>
        </div>

        <div id="admin-tab-body"></div>
      `;

      if (activeTab === 'orders') await renderOrdersTab(stats.recentOrders);
      if (activeTab === 'bookings') await renderBookingsTab();
      if (activeTab === 'restaurants') renderRestaurantsTab();
      if (activeTab === 'menu') await renderMenuTab();
    } catch (err) {
      root.innerHTML = `<div class="card" style="color:#DC2626;">${FoodFusion.escapeHtml(err.message)}</div>`;
    }
  }

  function switchTab(tab) {
    activeTab = tab;
    loadDashboard();
  }

  async function renderOrdersTab(orders) {
    const body = document.getElementById('admin-tab-body');
    const statuses = ['PLACED', 'CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED'];
    body.innerHTML = `
      <div class="card" style="overflow-x:auto;">
        <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">Recent Orders</h3>
        <table class="data-table">
          <thead>
            <tr>
              <th>Order #</th>
              <th>Customer</th>
              <th>Restaurant</th>
              <th>Amount</th>
              <th>Payment</th>
              <th>Status</th>
              <th>Update Status</th>
            </tr>
          </thead>
          <tbody>
            ${orders.map(o => `
              <tr>
                <td><strong>${FoodFusion.escapeHtml(o.orderNumber)}</strong></td>
                <td>${FoodFusion.escapeHtml(o.customerName)}</td>
                <td>${FoodFusion.escapeHtml(o.restaurantName)}</td>
                <td><strong>₹${o.totalAmount.toFixed(0)}</strong></td>
                <td>${FoodFusion.escapeHtml(o.paymentMethod)}</td>
                <td><span class="status-pill status-${o.status}">${o.status.replace(/_/g, ' ')}</span></td>
                <td>
                  <select class="form-control" style="padding:5px 8px;font-size:12px;" onchange="AdminPage.updateOrderStatus(${o.id}, this.value)">
                    ${statuses.map(s => `<option value="${s}" ${o.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                  </select>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;
  }

  async function updateOrderStatus(orderId, status) {
    try {
      await FoodFusion.apiFetch(`/api/admin/orders/${orderId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status })
      });
      FoodFusion.showToast('Order status updated', 'success');
      loadDashboard();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  function renderRestaurantsTab() {
    const body = document.getElementById('admin-tab-body');
    body.innerHTML = `
      <div class="two-col-layout" style="margin-top:0;">
        <div class="card" style="overflow-x:auto;">
          <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">All Restaurants (${restaurants.length})</h3>
          <table class="data-table">
            <thead>
              <tr><th>Name</th><th>City</th><th>Rating</th><th>Status</th><th>Action</th></tr>
            </thead>
            <tbody>
              ${restaurants.map(r => `
                <tr>
                  <td><a href="/restaurant.html?id=${r.id}" style="font-weight:700;color:var(--foodfusion-red-dark);">${FoodFusion.escapeHtml(r.name)}</a></td>
                  <td>${FoodFusion.escapeHtml(r.locality)}, ${FoodFusion.escapeHtml(r.city)}</td>
                  <td>${r.rating} ★</td>
                  <td>${r.open ? '<span class="status-pill status-DELIVERED">OPEN</span>' : '<span class="status-pill status-CANCELLED">CLOSED</span>'}</td>
                  <td>
                    <button class="btn-outline" style="padding:5px 10px;font-size:12px;" onclick="AdminPage.toggleRestOpen(${r.id})">
                      ${r.open ? 'Close Kitchen' : 'Open Kitchen'}
                    </button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>

        <div class="card">
          <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">Add New Restaurant</h3>
          <form id="add-rest-form">
            <div class="form-group"><label>Restaurant Name</label><input id="ar-name" class="form-control" required /></div>
            <div class="form-group"><label>Cuisines</label><input id="ar-cuisines" class="form-control" placeholder="Biryani, North Indian" required /></div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
              <div class="form-group"><label>City</label><input id="ar-city" class="form-control" value="Bengaluru" required /></div>
              <div class="form-group"><label>Locality</label><input id="ar-locality" class="form-control" placeholder="Indiranagar" required /></div>
            </div>
            <div class="form-group"><label>Address</label><input id="ar-addr" class="form-control" required /></div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
              <div class="form-group"><label>Delivery Mins</label><input type="number" id="ar-mins" class="form-control" value="28" required /></div>
              <div class="form-group"><label>Cost For Two (₹)</label><input type="number" id="ar-cost" class="form-control" value="500" required /></div>
            </div>
            <div class="form-group"><label>Image URL</label><input id="ar-img" class="form-control" value="https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=900&q=80" required /></div>
            <div class="form-group"><label>Offer Text</label><input id="ar-offer" class="form-control" placeholder="40% OFF up to ₹100" /></div>
            <label style="display:flex;align-items:center;gap:8px;margin-bottom:14px;font-size:14px;">
              <input type="checkbox" id="ar-veg" /> Pure Vegetarian Kitchen
            </label>
            <button type="submit" class="btn-primary" style="width:100%;">Create Restaurant</button>
          </form>
        </div>
      </div>
    `;

    document.getElementById('add-rest-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await FoodFusion.apiFetch('/api/admin/restaurants', {
          method: 'POST',
          body: JSON.stringify({
            name: document.getElementById('ar-name').value,
            tagline: '',
            cuisines: document.getElementById('ar-cuisines').value,
            city: document.getElementById('ar-city').value,
            locality: document.getElementById('ar-locality').value,
            address: document.getElementById('ar-addr').value,
            deliveryTimeMins: Number(document.getElementById('ar-mins').value),
            costForTwo: Number(document.getElementById('ar-cost').value),
            imageUrl: document.getElementById('ar-img').value,
            pureVeg: document.getElementById('ar-veg').checked,
            open: true,
            offerText: document.getElementById('ar-offer').value,
            featured: true
          })
        });
        FoodFusion.showToast('Restaurant added to FoodFusion!', 'success');
        loadDashboard();
      } catch (err) {
        FoodFusion.showToast(err.message, 'error');
      }
    });
  }

  async function toggleRestOpen(id) {
    await FoodFusion.apiFetch(`/api/admin/restaurants/${id}/toggle-open`, { method: 'PATCH' });
    FoodFusion.showToast('Kitchen status updated');
    loadDashboard();
  }

  async function renderMenuTab() {
    const body = document.getElementById('admin-tab-body');
    const detail = selectedRestId ? await FoodFusion.apiFetch(`/api/restaurants/${selectedRestId}`) : null;
    const menuItems = detail ? detail.menuItems : [];

    body.innerHTML = `
      <div class="two-col-layout" style="margin-top:0;">
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;gap:12px;">
            <h3 style="font-size:18px;font-weight:800;">Menu Items</h3>
            <select class="form-control" style="max-width:260px;" onchange="AdminPage.selectMenuRest(this.value)">
              ${restaurants.map(r => `<option value="${r.id}" ${r.id == selectedRestId ? 'selected' : ''}>${FoodFusion.escapeHtml(r.name)}</option>`).join('')}
            </select>
          </div>
          <table class="data-table">
            <thead><tr><th>Dish</th><th>Category</th><th>Price</th><th>Stock</th><th>Actions</th></tr></thead>
            <tbody>
              ${menuItems.map(m => `
                <tr>
                  <td>
                    <span class="veg-mark ${m.veg ? '' : 'nonveg'}" style="display:inline-flex;vertical-align:middle;margin-right:6px;"></span>
                    <strong>${FoodFusion.escapeHtml(m.name)}</strong>
                  </td>
                  <td>${FoodFusion.escapeHtml(m.category)}</td>
                  <td>₹${m.price}</td>
                  <td>${m.available ? '<span class="status-pill status-DELIVERED">In Stock</span>' : '<span class="status-pill status-CANCELLED">Out</span>'}</td>
                  <td style="display:flex;gap:6px;">
                    <button class="btn-outline" style="padding:4px 8px;font-size:11px;" onclick="AdminPage.toggleDish(${m.id})">Toggle</button>
                    <button class="btn-outline" style="padding:4px 8px;font-size:11px;color:#DC2626;" onclick="AdminPage.deleteDish(${m.id})">Del</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>

        <div class="card">
          <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">Add Dish to Selected Restaurant</h3>
          <form id="add-dish-form">
            <div class="form-group"><label>Dish Name</label><input id="ad-name" class="form-control" required /></div>
            <div class="form-group"><label>Description</label><textarea id="ad-desc" class="form-control" rows="2"></textarea></div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
              <div class="form-group">
                <label>Category</label>
                <select id="ad-cat" class="form-control">
                  <option>Recommended</option><option>Starters</option><option>Main Course</option>
                  <option>Biryani & Rice</option><option>Breads</option><option>Desserts</option><option>Beverages</option>
                </select>
              </div>
              <div class="form-group"><label>Price (₹)</label><input type="number" id="ad-price" class="form-control" value="249" required /></div>
            </div>
            <div style="display:flex;gap:16px;margin-bottom:14px;">
              <label style="font-size:13px;"><input type="checkbox" id="ad-veg" checked /> Veg</label>
              <label style="font-size:13px;"><input type="checkbox" id="ad-best" /> Bestseller</label>
            </div>
            <button type="submit" class="btn-primary" style="width:100%;">Add Dish</button>
          </form>
        </div>
      </div>
    `;

    document.getElementById('add-dish-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await FoodFusion.apiFetch('/api/admin/menu-items', {
          method: 'POST',
          body: JSON.stringify({
            restaurantId: Number(selectedRestId),
            name: document.getElementById('ad-name').value,
            description: document.getElementById('ad-desc').value,
            category: document.getElementById('ad-cat').value,
            price: Number(document.getElementById('ad-price').value),
            veg: document.getElementById('ad-veg').checked,
            bestseller: document.getElementById('ad-best').checked,
            available: true,
            spiceLevel: 'Medium'
          })
        });
        FoodFusion.showToast('Dish added!', 'success');
        loadDashboard();
      } catch (err) {
        FoodFusion.showToast(err.message, 'error');
      }
    });
  }

  function selectMenuRest(id) {
    selectedRestId = Number(id);
    renderMenuTab();
  }

  async function toggleDish(id) {
    await FoodFusion.apiFetch(`/api/admin/menu-items/${id}/toggle-available`, { method: 'PATCH' });
    FoodFusion.showToast('Dish availability updated');
    renderMenuTab();
  }

  async function deleteDish(id) {
    if (!confirm('Delete this dish?')) return;
    await FoodFusion.apiFetch(`/api/admin/menu-items/${id}`, { method: 'DELETE' });
    FoodFusion.showToast('Dish removed');
    renderMenuTab();
  }

  async function renderBookingsTab() {
    const body = document.getElementById('admin-tab-body');
    const bookings = await FoodFusion.apiFetch('/api/admin/bookings');
    const statuses = ['CONFIRMED', 'COMPLETED', 'CANCELLED'];
    body.innerHTML = `
      <div class="card" style="overflow-x:auto;">
        <h3 style="font-size:18px;font-weight:800;margin-bottom:14px;">Table Reservations (${bookings.length})</h3>
        ${bookings.length === 0 ? '<p style="color:var(--text-secondary);">No table bookings yet.</p>' : `
        <table class="data-table">
          <thead><tr><th>Code</th><th>Guest</th><th>Restaurant</th><th>Date &amp; Slot</th><th>Party</th><th>Status</th><th>Update</th></tr></thead>
          <tbody>
            ${bookings.map(b => `
              <tr>
                <td><strong>${FoodFusion.escapeHtml(b.bookingCode)}</strong></td>
                <td>${FoodFusion.escapeHtml(b.customerName)}</td>
                <td>${FoodFusion.escapeHtml(b.restaurantName)}</td>
                <td>${b.bookingDate} · ${FoodFusion.escapeHtml(b.timeSlot)}</td>
                <td>${b.guests} (${FoodFusion.escapeHtml(b.seatingPreference)})</td>
                <td><span class="status-pill status-${b.status}">${b.status}</span></td>
                <td>
                  <select class="form-control" style="padding:5px 8px;font-size:12px;" onchange="AdminPage.updateBookingStatus(${b.id}, this.value)">
                    ${statuses.map(s => `<option value="${s}" ${b.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                  </select>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>`}
      </div>
    `;
  }

  async function updateBookingStatus(id, status) {
    await FoodFusion.apiFetch(`/api/admin/bookings/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status })
    });
    FoodFusion.showToast('Booking status updated', 'success');
    loadDashboard();
  }

  return { init, switchTab, updateOrderStatus, toggleRestOpen, selectMenuRest, toggleDish, deleteDish, updateBookingStatus };
})();

document.addEventListener('DOMContentLoaded', AdminPage.init);
