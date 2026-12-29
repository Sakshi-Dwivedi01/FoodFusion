const RestaurantPage = (() => {
  let detail = null;
  let cartMap = {}; // menuItemId -> quantity
  let activeCategory = 'ALL';
  let pendingReplaceAction = null;
  let selectedBookingSlot = '07:30 PM';

  function getRestId() {
    const params = new URLSearchParams(window.location.search);
    return params.get('id') || '1';
  }

  async function init() {
    FoodFusion.initCommon('restaurant');
    window.onFoodFusionCartUpdate = syncAndRenderMenu;
    window.onFoodFusionAuthChange = syncAndRenderMenu;

    await Promise.all([loadRestaurant(), loadCoupons()]);
    await syncAndRenderMenu();
    bindEvents();
    if (window.location.hash === '#book-table') {
      openBookingModal();
    }
  }

  function bindEvents() {
    document.getElementById('veg-only-toggle').addEventListener('change', renderMenu);
    document.getElementById('menu-search-input').addEventListener('input', renderMenu);

    document.getElementById('review-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      if (!FoodFusion.getToken()) {
        FoodFusion.openAuthModal('login');
        FoodFusion.showToast('Please sign in to post a review');
        return;
      }
      try {
        const payload = {
          rating: Number(document.getElementById('rev-rating').value),
          orderType: document.getElementById('rev-type').value,
          comment: document.getElementById('rev-comment').value.trim()
        };
        const saved = await FoodFusion.apiFetch(`/api/restaurants/${detail.restaurant.id}/reviews`, {
          method: 'POST',
          body: JSON.stringify(payload)
        });
        detail.reviews.unshift(saved);
        document.getElementById('rev-comment').value = '';
        renderReviews();
        FoodFusion.showToast('Thank you for reviewing!', 'success');
      } catch (err) {
        FoodFusion.showToast(err.message, 'error');
      }
    });

    const bkDate = document.getElementById('bk-date');
    if (bkDate) {
      bkDate.value = new Date().toISOString().split('T')[0];
      bkDate.min = bkDate.value;
    }

    document.getElementById('table-booking-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      if (!FoodFusion.getToken()) {
        closeBookingModal();
        FoodFusion.openAuthModal('login');
        FoodFusion.showToast('Please sign in to reserve a table');
        return;
      }
      try {
        const res = await FoodFusion.apiFetch('/api/bookings', {
          method: 'POST',
          body: JSON.stringify({
            restaurantId: detail.restaurant.id,
            bookingDate: document.getElementById('bk-date').value,
            timeSlot: selectedBookingSlot,
            guests: Number(document.getElementById('bk-guests').value),
            seatingPreference: document.getElementById('bk-seating').value,
            specialOccasion: document.getElementById('bk-occasion').value
          })
        });
        closeBookingModal();
        FoodFusion.showToast(`Table confirmed! Code: ${res.bookingCode}`, 'success');
      } catch (err) {
        FoodFusion.showToast(err.message, 'error');
      }
    });
  }

  async function loadRestaurant() {
    const id = getRestId();
    detail = await FoodFusion.apiFetch(`/api/restaurants/${id}`);
    const r = detail.restaurant;

    document.title = `${r.name} — Food Fusion`;
    document.getElementById('bc-city').textContent = r.city;
    document.getElementById('bc-name').textContent = r.name;

    document.getElementById('rest-hero').innerHTML = `
      <img ${FoodFusion.imgProps(r.bannerUrl || r.imageUrl, r.name)} />
      <img ${FoodFusion.imgProps(r.imageUrl, r.name)} />
    `;

    document.getElementById('rest-header').innerHTML = `
      <div>
        <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
          <h1 class="rest-title">${FoodFusion.escapeHtml(r.name)}</h1>
          ${r.goldPartner ? '<span class="gold-pill">👑 GOLD PARTNER</span>' : ''}
          ${r.pureVeg ? '<span class="pure-veg-pill" style="background:var(--foodfusion-green-soft);padding:4px 10px;border-radius:999px;font-size:12px;">🟢 Pure Veg</span>' : ''}
          ${!r.open ? '<span style="background:#FEE2E2;color:#B91C1C;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:700;">Currently Closed</span>' : ''}
        </div>
        <p style="font-size:15px;color:var(--text-secondary);margin-top:4px;">${FoodFusion.escapeHtml(r.cuisines)}</p>
        <p style="font-size:14px;color:var(--text-muted);margin-top:4px;">📍 ${FoodFusion.escapeHtml(r.address)} &nbsp;·&nbsp; 🕒 ${FoodFusion.escapeHtml(r.openHours)}</p>
        <p style="font-size:13px;color:var(--text-secondary);margin-top:8px;">⚡ Delivery in <strong>${r.deliveryTimeMins} mins</strong> &nbsp;|&nbsp; ₹${r.costForTwo} for two &nbsp;|&nbsp; ${r.distanceKm} km away</p>
      </div>
      <div style="display:flex;flex-direction:column;align-items:flex-end;gap:10px;">
        <div style="border:1px solid var(--border);border-radius:12px;padding:10px 16px;text-align:center;box-shadow:var(--shadow-sm);">
          <div style="font-size:20px;font-weight:800;color:var(--foodfusion-green);">${r.rating.toFixed(1)} ★</div>
          <div style="font-size:12px;color:var(--text-muted);">${r.ratingCount} ratings</div>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:flex-end;">
          ${r.diningAvailable ? `<button class="btn-primary" style="padding:8px 14px;font-size:13px;" onclick="RestaurantPage.openBookingModal()">🍽️ Book a Table</button>` : ''}
          <button class="btn-outline" id="fav-toggle-btn" onclick="RestaurantPage.toggleFavorite()">
            ${r.favorite ? '♥ Saved' : '♡ Bookmark'}
          </button>
        </div>
      </div>
    `;

    renderReviews();
  }

  async function loadCoupons() {
    try {
      const coupons = await FoodFusion.apiFetch('/api/coupons');
      document.getElementById('coupon-strip').innerHTML = coupons.map(c => `
        <div class="coupon-pill" onclick="navigator.clipboard?.writeText('${c.code}'); FoodFusion.showToast('Copied code ${c.code}!', 'success')">
          <div style="font-size:14px;font-weight:800;color:var(--foodfusion-red-dark);">🏷️ ${FoodFusion.escapeHtml(c.code)}</div>
          <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">${FoodFusion.escapeHtml(c.description)}</div>
        </div>
      `).join('');
    } catch (e) {
      console.error(e);
    }
  }

  async function syncAndRenderMenu() {
    const cart = await FoodFusion.getCartData();
    cartMap = {};
    (cart.items || []).forEach(i => { cartMap[i.menuItemId] = i.quantity; });

    const sticky = document.getElementById('sticky-cart-bar');
    if (cart.totalQuantity > 0) {
      document.getElementById('sticky-cart-summary').textContent =
        `${cart.totalQuantity} Item${cart.totalQuantity > 1 ? 's' : ''} | ₹${cart.subtotal.toFixed(0)} · from ${cart.restaurantName}`;
      sticky.classList.add('visible');
    } else {
      sticky.classList.remove('visible');
    }
    if (detail) renderMenu();
  }

  function renderMenu() {
    const vegOnly = document.getElementById('veg-only-toggle').checked;
    const q = document.getElementById('menu-search-input').value.trim().toLowerCase();

    const filtered = detail.menuItems.filter(m => {
      if (vegOnly && !m.veg) return false;
      if (q && !m.name.toLowerCase().includes(q) && !(m.description || '').toLowerCase().includes(q)) return false;
      return true;
    });

    // Build categories list
    const catCounts = {};
    filtered.forEach(m => { catCounts[m.category] = (catCounts[m.category] || 0) + 1; });
    const categories = Object.keys(catCounts);

    const sidebar = document.getElementById('menu-sidebar');
    sidebar.innerHTML = `
      <div class="menu-cat-link ${activeCategory === 'ALL' ? 'active' : ''}" onclick="RestaurantPage.setCategory('ALL')">
        <span>All Dishes</span><span>${filtered.length}</span>
      </div>
      ${categories.map(cat => `
        <div class="menu-cat-link ${activeCategory === cat ? 'active' : ''}" onclick="RestaurantPage.setCategory('${FoodFusion.escapeHtml(cat)}')">
          <span>${FoodFusion.escapeHtml(cat)}</span><span>${catCounts[cat]}</span>
        </div>
      `).join('')}
    `;

    const visibleCategories = activeCategory === 'ALL' ? categories : categories.filter(c => c === activeCategory);
    const container = document.getElementById('menu-items-container');

    if (filtered.length === 0) {
      container.innerHTML = `<div style="padding:40px;text-align:center;color:var(--text-secondary);">No dishes matched your filter.</div>`;
      return;
    }

    container.innerHTML = visibleCategories.map(cat => {
      const items = filtered.filter(m => m.category === cat);
      return `
        <div style="margin-bottom:28px;">
          <h3 style="font-size:19px;font-weight:800;margin-bottom:8px;padding-bottom:8px;border-bottom:2px solid var(--text-primary);display:inline-block;">
            ${FoodFusion.escapeHtml(cat)} (${items.length})
          </h3>
          ${items.map(item => renderMenuItem(item)).join('')}
        </div>
      `;
    }).join('');
  }

  function renderMenuItem(item) {
    const qty = cartMap[item.id] || 0;
    const controls = !item.available
      ? `<span style="font-size:12px;font-weight:700;color:#B91C1C;background:#FEE2E2;padding:5px 10px;border-radius:6px;">Out of Stock</span>`
      : qty === 0
        ? `<button class="btn-add" onclick="RestaurantPage.changeQty(${item.id}, 1)">ADD</button>`
        : `<div class="qty-stepper">
            <button onclick="RestaurantPage.changeQty(${item.id}, ${qty - 1})">−</button>
            <span>${qty}</span>
            <button onclick="RestaurantPage.changeQty(${item.id}, ${qty + 1})">+</button>
          </div>`;

    return `
      <div class="menu-item-card">
        <div class="menu-item-info" style="cursor:pointer;" onclick="RestaurantPage.openDishModal(${item.id})">
          <div style="display:flex;align-items:center;gap:6px;margin-bottom:6px;">
            <span class="veg-mark ${item.veg ? '' : 'nonveg'}"></span>
            ${item.bestseller ? '<span class="bestseller-tag">★ Bestseller</span>' : ''}
            <span style="font-size:11px;font-weight:700;color:var(--foodfusion-green);">★ ${item.rating || 4.5}</span>
            <span style="font-size:11px;color:var(--text-muted);">${FoodFusion.escapeHtml(item.spiceLevel || '')}</span>
          </div>
          <h4 style="font-size:17px;font-weight:700;">${FoodFusion.escapeHtml(item.name)}</h4>
          <div style="font-size:15px;font-weight:700;margin:4px 0;">
            ₹${item.price}
            ${item.originalPrice ? `<span style="text-decoration:line-through;color:var(--text-muted);font-weight:400;margin-left:6px;font-size:13px;">₹${item.originalPrice}</span>` : ''}
          </div>
          <p style="font-size:13px;color:var(--text-secondary);max-width:520px;margin-top:4px;">${FoodFusion.escapeHtml(item.description || '')}</p>
        </div>
        <div class="menu-item-media">
          <img ${FoodFusion.imgProps(item.imageUrl, item.name)} style="cursor:pointer;" onclick="RestaurantPage.openDishModal(${item.id})" />
          <div class="add-btn-wrap">${controls}</div>
        </div>
      </div>
    `;
  }

  async function changeQty(menuItemId, newQty, replaceExisting = false) {
    const item = detail.menuItems.find(m => m.id === menuItemId);
    if (!item) return;
    try {
      await FoodFusion.mutateCart(item, newQty, replaceExisting);
      await syncAndRenderMenu();
    } catch (err) {
      if (err.status === 409) {
        pendingReplaceAction = () => changeQty(menuItemId, newQty, true);
        document.getElementById('conflict-msg').textContent = err.message;
        document.getElementById('conflict-modal').classList.add('open');
      } else {
        FoodFusion.showToast(err.message, 'error');
      }
    }
  }

  function dismissConflict() {
    pendingReplaceAction = null;
    document.getElementById('conflict-modal').classList.remove('open');
  }

  async function confirmReplaceCart() {
    const act = pendingReplaceAction;
    dismissConflict();
    if (act) await act();
  }

  function setCategory(cat) {
    activeCategory = cat;
    renderMenu();
  }

  function renderReviews() {
    const list = document.getElementById('reviews-list');
    if (!detail.reviews || detail.reviews.length === 0) {
      list.innerHTML = `<div class="card" style="color:var(--text-secondary);">No reviews yet. Be the first to review!</div>`;
      return;
    }
    list.innerHTML = detail.reviews.map(rev => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
          <div>
            <strong style="font-size:15px;">${FoodFusion.escapeHtml(rev.userName)}</strong>
            <span style="font-size:12px;color:var(--text-muted);margin-left:8px;">${FoodFusion.escapeHtml(rev.orderType)}</span>
          </div>
          <span class="rating-badge">${rev.rating} ★</span>
        </div>
        <p style="font-size:14px;color:var(--text-secondary);">${FoodFusion.escapeHtml(rev.comment)}</p>
        <div style="font-size:11px;color:var(--text-muted);margin-top:8px;">${new Date(rev.createdAt).toLocaleDateString()}</div>
      </div>
    `).join('');
  }

  async function toggleFavorite() {
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      return;
    }
    const res = await FoodFusion.apiFetch(`/api/user/favorites/${detail.restaurant.id}`, { method: 'POST' });
    detail.restaurant.favorite = res.favorite;
    document.getElementById('fav-toggle-btn').textContent = res.favorite ? '♥ Saved' : '♡ Bookmark';
    FoodFusion.showToast(res.favorite ? 'Saved to favorites' : 'Removed from favorites');
  }

  function openDishModal(menuItemId) {
    const item = detail.menuItems.find(m => m.id === menuItemId);
    if (!item) return;
    document.getElementById('dish-modal-body').innerHTML = `
      <img ${FoodFusion.imgProps(item.imageUrl, item.name)} style="width:100%;height:230px;object-fit:cover;" />
      <div style="padding:20px 24px;">
        <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px;">
          <span class="veg-mark ${item.veg ? '' : 'nonveg'}"></span>
          ${item.bestseller ? '<span class="bestseller-tag">★ Bestseller</span>' : ''}
          <span style="font-size:12px;font-weight:700;color:var(--foodfusion-green);">★ ${item.rating || 4.5}</span>
          <span style="font-size:12px;color:var(--text-muted);">${FoodFusion.escapeHtml(item.spiceLevel || '')}</span>
        </div>
        <h3 style="font-size:21px;font-weight:800;">${FoodFusion.escapeHtml(item.name)}</h3>
        <p style="font-size:14px;color:var(--text-secondary);margin:8px 0 18px;">${FoodFusion.escapeHtml(item.description || '')}</p>
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <div style="font-size:20px;font-weight:800;">₹${item.price}</div>
          <button class="btn-primary" onclick="RestaurantPage.changeQty(${item.id}, ${(cartMap[item.id] || 0) + 1}); RestaurantPage.closeDishModal();">
            + Add to Cart
          </button>
        </div>
      </div>
    `;
    document.getElementById('dish-modal').classList.add('open');
  }

  function closeDishModal() {
    document.getElementById('dish-modal').classList.remove('open');
  }

  function openBookingModal() {
    if (!detail) return;
    document.getElementById('booking-rest-sub').textContent = `${detail.restaurant.name} · ${detail.restaurant.locality}`;
    document.getElementById('booking-modal').classList.add('open');
  }

  function closeBookingModal() {
    document.getElementById('booking-modal').classList.remove('open');
  }

  function selectSlot(slot, btn) {
    selectedBookingSlot = slot;
    document.querySelectorAll('#bk-slots .time-slot-pill').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
  }

  return {
    init, setCategory, changeQty, dismissConflict, confirmReplaceCart, toggleFavorite,
    openDishModal, closeDishModal, openBookingModal, closeBookingModal, selectSlot
  };
})();

document.addEventListener('DOMContentLoaded', RestaurantPage.init);
