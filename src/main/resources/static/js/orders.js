const OrdersPage = (() => {
  const STAGES = [
    { key: 'PLACED', label: 'Order Placed', pct: 10 },
    { key: 'CONFIRMED', label: 'Confirmed', pct: 30 },
    { key: 'PREPARING', label: 'Preparing', pct: 55 },
    { key: 'OUT_FOR_DELIVERY', label: 'On the Way', pct: 82 },
    { key: 'DELIVERED', label: 'Delivered', pct: 100 }
  ];

  let activeTab = 'orders';
  let cachedOrders = [];
  let cachedBookings = [];
  let autoTimers = {};

  async function init() {
    FoodFusion.initCommon('orders');
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      document.getElementById('orders-container').innerHTML = `
        <div class="card" style="text-align:center;padding:48px;">
          <h3>Sign in to view your Food Fusion orders and table reservations</h3>
          <button class="btn-primary" style="margin-top:12px;" onclick="FoodFusion.openAuthModal('login')">Sign In</button>
        </div>`;
      window.onFoodFusionAuthChange = loadData;
      return;
    }
    await loadData();
  }

  function switchTab(tab) {
    activeTab = tab;
    document.getElementById('tab-orders-btn').classList.toggle('active', tab === 'orders');
    document.getElementById('tab-bookings-btn').classList.toggle('active', tab === 'bookings');
    renderCurrentTab();
  }

  async function loadData() {
    const container = document.getElementById('orders-container');
    try {
      const [orders, bookings] = await Promise.all([
        FoodFusion.apiFetch('/api/orders'),
        FoodFusion.apiFetch('/api/bookings')
      ]);
      cachedOrders = orders;
      cachedBookings = bookings;
      renderCurrentTab();
    } catch (err) {
      container.innerHTML = `<div class="card" style="color:#DC2626;">${FoodFusion.escapeHtml(err.message)}</div>`;
    }
  }

  function renderCurrentTab() {
    const container = document.getElementById('orders-container');
    if (activeTab === 'bookings') {
      if (cachedBookings.length === 0) {
        container.innerHTML = `
          <div class="card" style="text-align:center;padding:56px;">
            <div style="font-size:48px;margin-bottom:10px;">🍽️</div>
            <h3 style="font-size:20px;font-weight:800;">No table reservations yet</h3>
            <p style="color:var(--text-secondary);margin:8px 0 18px;">Explore Dining Out on Food Fusion to book a table instantaneously.</p>
            <a href="/" class="btn-primary">Find Dining Spots</a>
          </div>`;
        return;
      }
      container.innerHTML = cachedBookings.map(b => `
        <article class="card" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:16px;">
          <div style="display:flex;gap:14px;align-items:center;">
            <img ${FoodFusion.imgProps(b.restaurantImageUrl, b.restaurantName)} style="width:72px;height:72px;border-radius:10px;object-fit:cover;" />
            <div>
              <a href="/restaurant.html?id=${b.restaurantId}" style="font-size:19px;font-weight:800;">${FoodFusion.escapeHtml(b.restaurantName)}</a>
              <div style="font-size:13px;color:var(--text-secondary);">${FoodFusion.escapeHtml(b.restaurantLocality)} · Code <strong>${FoodFusion.escapeHtml(b.bookingCode)}</strong></div>
              <div style="font-size:13px;margin-top:4px;">📅 <strong>${b.bookingDate}</strong> at <strong>${FoodFusion.escapeHtml(b.timeSlot)}</strong> · 👥 ${b.guests} Guests · ${FoodFusion.escapeHtml(b.seatingPreference)}</div>
              ${b.specialOccasion ? `<div style="font-size:12px;color:var(--foodfusion-red-dark);margin-top:2px;">🎉 ${FoodFusion.escapeHtml(b.specialOccasion)}</div>` : ''}
            </div>
          </div>
          <div style="text-align:right;display:flex;flex-direction:column;align-items:flex-end;gap:8px;">
            <span class="status-pill status-${b.status}">${b.status}</span>
            ${b.status === 'CONFIRMED' ? `<button class="btn-outline" style="padding:6px 12px;font-size:12px;color:#DC2626;" onclick="OrdersPage.cancelBooking(${b.id})">Cancel Booking</button>` : ''}
          </div>
        </article>
      `).join('');
      return;
    }

    if (cachedOrders.length === 0) {
      container.innerHTML = `
        <div class="card" style="text-align:center;padding:56px;">
          <div style="font-size:48px;margin-bottom:10px;">🥡</div>
          <h3 style="font-size:20px;font-weight:800;">No orders placed yet</h3>
          <p style="color:var(--text-secondary);margin:8px 0 18px;">Explore top restaurants near you and place your first order!</p>
          <a href="/" class="btn-primary">Discover Food</a>
        </div>`;
      return;
    }
    container.innerHTML = cachedOrders.map(o => renderOrderCard(o)).join('');
  }

  function renderLiveMap(o, pct) {
    const riderX = 60 + ((pct / 100) * 480);
    return `
      <div class="live-map-card">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
          <span style="font-size:13px;font-weight:800;color:#065F46;">📍 Live Delivery Route</span>
          <span style="font-size:12px;font-weight:700;color:#1D4ED8;">ETA ~${o.estimatedDeliveryMins} mins</span>
        </div>
        <svg viewBox="0 0 600 84" style="width:100%;height:74px;display:block;">
          <line x1="60" y1="44" x2="540" y2="44" stroke="#CBD5E1" stroke-width="6" stroke-linecap="round" stroke-dasharray="10 8" />
          <line x1="60" y1="44" x2="${riderX}" y2="44" stroke="#24963F" stroke-width="6" stroke-linecap="round" />
          <circle cx="60" cy="44" r="14" fill="#EF4F5F" />
          <text x="60" y="49" text-anchor="middle" font-size="14">🍳</text>
          <text x="60" y="74" text-anchor="middle" font-size="11" font-weight="700" fill="#334155">Kitchen</text>

          <circle cx="540" cy="44" r="14" fill="#24963F" />
          <text x="540" y="49" text-anchor="middle" font-size="14">🏠</text>
          <text x="540" y="74" text-anchor="middle" font-size="11" font-weight="700" fill="#334155">You</text>

          <g transform="translate(${riderX}, 28)">
            <rect x="-18" y="-12" width="36" height="24" rx="12" fill="#18181B" />
            <text x="0" y="5" text-anchor="middle" font-size="14">🛵</text>
          </g>
        </svg>
      </div>
    `;
  }

  function renderOrderCard(o) {
    const isCancelled = o.status === 'CANCELLED';
    const isActive = !isCancelled && o.status !== 'DELIVERED';
    const currentStageIdx = STAGES.findIndex(s => s.key === o.status);
    const pct = currentStageIdx >= 0 ? STAGES[currentStageIdx].pct : 0;

    const trackerHtml = isCancelled
      ? `<div style="background:#FEE2E2;color:#B91C1C;padding:12px 16px;border-radius:10px;font-weight:700;margin:14px 0;">
           ✕ Order Cancelled (${FoodFusion.escapeHtml(o.paymentStatus)})
         </div>`
      : `
        ${isActive ? renderLiveMap(o, pct) : ''}
        <div class="tracker-steps">
           ${STAGES.map((s, idx) => {
             const cls = idx < currentStageIdx || o.status === 'DELIVERED'
               ? 'done'
               : idx === currentStageIdx ? 'active' : '';
             return `
               <div class="tracker-step ${cls}">
                 <div class="tracker-dot">${cls === 'done' ? '✓' : idx + 1}</div>
                 <div class="tracker-label">${s.label}</div>
               </div>`;
           }).join('')}
         </div>`;

    return `
      <article class="card">
        <div style="display:flex;justify-content:space-between;align-items:flex-start;flex-wrap:wrap;gap:14px;padding-bottom:14px;border-bottom:1px solid var(--border);">
          <div style="display:flex;gap:14px;align-items:center;">
            <img ${FoodFusion.imgProps(o.restaurantImageUrl, o.restaurantName)} style="width:68px;height:68px;border-radius:10px;object-fit:cover;" />
            <div>
              <a href="/restaurant.html?id=${o.restaurantId}" style="font-size:19px;font-weight:800;">${FoodFusion.escapeHtml(o.restaurantName)}</a>
              <div style="font-size:13px;color:var(--text-secondary);">${FoodFusion.escapeHtml(o.restaurantLocality || '')} · Order <strong>#${FoodFusion.escapeHtml(o.orderNumber)}</strong></div>
              <div style="font-size:12px;color:var(--text-muted);margin-top:2px;">Placed on ${new Date(o.createdAt).toLocaleString()}</div>
            </div>
          </div>
          <div style="text-align:right;">
            <span class="status-pill status-${o.status}">${o.status.replace(/_/g, ' ')}</span>
            <div style="font-size:18px;font-weight:800;margin-top:6px;">₹${o.totalAmount.toFixed(2)}</div>
            <div style="font-size:12px;color:var(--text-muted);">${FoodFusion.escapeHtml(o.paymentMethod)} (${FoodFusion.escapeHtml(o.paymentStatus)})</div>
          </div>
        </div>

        ${trackerHtml}

        ${isActive && o.deliveryPartnerName ? `
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;background:var(--bg-subtle);padding:12px 16px;border-radius:10px;margin-bottom:14px;">
            <div>
              <div style="font-size:13px;font-weight:700;">🛵 Delivery Partner: ${FoodFusion.escapeHtml(o.deliveryPartnerName)}</div>
              <div style="font-size:12px;color:var(--text-secondary);">📞 ${FoodFusion.escapeHtml(o.deliveryPartnerPhone)} · Est. ${o.estimatedDeliveryMins} mins</div>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button class="btn-outline" style="padding:7px 12px;font-size:12px;" onclick="OrdersPage.advanceStatus(${o.id})">⚡ Next Stage</button>
              <button class="btn-outline" style="padding:7px 12px;font-size:12px;border-color:var(--foodfusion-green);color:var(--foodfusion-green);" onclick="OrdersPage.toggleAutoDemo(${o.id})">${autoTimers[o.id] ? '⏸ Stop Live Demo' : '▶ Auto-Track Demo'}</button>
              ${(o.status === 'PLACED' || o.status === 'CONFIRMED')
                ? `<button class="btn-outline" style="padding:7px 12px;font-size:12px;color:#DC2626;border-color:#FCA5A5;" onclick="OrdersPage.cancelOrder(${o.id})">Cancel</button>`
                : ''}
            </div>
          </div>` : ''}

        <div style="display:grid;grid-template-columns:1.5fr 1fr;gap:16px;align-items:start;">
          <div>
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;margin-bottom:6px;">Items Ordered</div>
            ${o.items.map(i => `
              <div style="display:flex;justify-content:space-between;font-size:14px;margin-bottom:4px;">
                <span><span class="veg-mark ${i.veg ? '' : 'nonveg'}" style="display:inline-flex;vertical-align:middle;margin-right:6px;"></span> ${i.quantity} × ${FoodFusion.escapeHtml(i.itemName)}</span>
                <span>₹${(i.itemPrice * i.quantity).toFixed(0)}</span>
              </div>
            `).join('')}
          </div>
          <div style="font-size:13px;color:var(--text-secondary);">
            <div style="font-size:12px;font-weight:700;color:var(--text-muted);text-transform:uppercase;margin-bottom:6px;">Delivered To</div>
            <p>${FoodFusion.escapeHtml(o.deliveryAddressText)}</p>
            ${o.cookingInstructions ? `<p style="margin-top:6px;">📝 <em>"${FoodFusion.escapeHtml(o.cookingInstructions)}"</em></p>` : ''}
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:12px;">
              <button class="btn-primary" style="padding:8px 14px;font-size:13px;" onclick='OrdersPage.reorder(${JSON.stringify(o).replace(/'/g, "&#39;")})'>
                ↻ Reorder
              </button>
              <button class="btn-outline" style="padding:8px 14px;font-size:13px;" onclick='OrdersPage.openReceipt(${JSON.stringify(o).replace(/'/g, "&#39;")})'>
                🧾 Receipt
              </button>
            </div>
          </div>
        </div>
      </article>
    `;
  }

  async function advanceStatus(id) {
    try {
      const updated = await FoodFusion.apiFetch(`/api/orders/${id}/advance`, { method: 'POST' });
      if (updated.status === 'DELIVERED' && autoTimers[id]) {
        clearInterval(autoTimers[id]);
        delete autoTimers[id];
      }
      FoodFusion.showToast(`Order status: ${updated.status.replace(/_/g, ' ')}`, 'success');
      await loadData();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  function toggleAutoDemo(id) {
    if (autoTimers[id]) {
      clearInterval(autoTimers[id]);
      delete autoTimers[id];
      renderCurrentTab();
      return;
    }
    autoTimers[id] = setInterval(() => advanceStatus(id), 2500);
    FoodFusion.showToast('Live order simulation started!');
    renderCurrentTab();
  }

  async function cancelOrder(id) {
    if (!confirm('Are you sure you want to cancel this order?')) return;
    try {
      await FoodFusion.apiFetch(`/api/orders/${id}/cancel`, { method: 'POST' });
      FoodFusion.showToast('Order cancelled. Refund processed if prepaid.', 'success');
      await loadData();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  async function cancelBooking(id) {
    if (!confirm('Cancel this table reservation?')) return;
    try {
      await FoodFusion.apiFetch(`/api/bookings/${id}/cancel`, { method: 'POST' });
      FoodFusion.showToast('Table reservation cancelled.');
      await loadData();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  async function reorder(order) {
    try {
      for (let i = 0; i < order.items.length; i++) {
        const item = order.items[i];
        await FoodFusion.mutateCart(
          { menuItemId: item.menuItemId, restaurantId: order.restaurantId, restaurantName: order.restaurantName },
          item.quantity,
          i === 0
        );
      }
      FoodFusion.showToast('Items added to your cart!', 'success');
      FoodFusion.openCartDrawer();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  function openReceipt(o) {
    document.getElementById('receipt-body').innerHTML = `
      <div style="text-align:center;border-bottom:1px dashed var(--border);padding-bottom:12px;margin-bottom:12px;">
        <div class="brand-logo" style="font-size:26px;">Food Fusion</div>
        <div style="font-size:13px;color:var(--text-secondary);">Tax Invoice &amp; Order Receipt</div>
        <div style="font-size:12px;font-weight:700;margin-top:4px;">#${FoodFusion.escapeHtml(o.orderNumber)} · ${new Date(o.createdAt).toLocaleString()}</div>
      </div>
      <div style="font-size:14px;font-weight:700;margin-bottom:8px;">${FoodFusion.escapeHtml(o.restaurantName)}</div>
      ${o.items.map(i => `
        <div class="bill-row"><span>${i.quantity} × ${FoodFusion.escapeHtml(i.itemName)}</span><span>₹${(i.itemPrice * i.quantity).toFixed(2)}</span></div>
      `).join('')}
      <hr style="border:none;border-top:1px dashed var(--border);margin:10px 0;" />
      <div class="bill-row"><span>Subtotal</span><span>₹${o.subtotal.toFixed(2)}</span></div>
      <div class="bill-row"><span>Delivery Fee</span><span>₹${o.deliveryFee.toFixed(2)}</span></div>
      <div class="bill-row"><span>Platform Fee + GST</span><span>₹${(o.platformFee + o.taxAmount).toFixed(2)}</span></div>
      ${o.tipAmount > 0 ? `<div class="bill-row"><span>Delivery Tip</span><span>₹${o.tipAmount.toFixed(2)}</span></div>` : ''}
      ${o.discountAmount > 0 ? `<div class="bill-row" style="color:var(--foodfusion-green);"><span>Savings</span><span>−₹${o.discountAmount.toFixed(2)}</span></div>` : ''}
      <div class="bill-row total"><span>Grand Total (${FoodFusion.escapeHtml(o.paymentMethod)})</span><span>₹${o.totalAmount.toFixed(2)}</span></div>
      <button class="btn-primary" style="width:100%;margin-top:12px;" onclick="window.print()">🖨️ Print Receipt</button>
    `;
    document.getElementById('receipt-modal').classList.add('open');
  }

  function closeReceipt() {
    document.getElementById('receipt-modal').classList.remove('open');
  }

  return { init, switchTab, advanceStatus, toggleAutoDemo, cancelOrder, cancelBooking, reorder, openReceipt, closeReceipt };
})();

document.addEventListener('DOMContentLoaded', OrdersPage.init);
