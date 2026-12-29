const Home = (() => {
  const state = {
    mode: 'delivery', // delivery | dining | gold
    city: '',
    cuisine: '',
    search: '',
    pureVeg: false,
    minRating: null,
    hasOffer: false,
    maxDeliveryMins: null,
    sortBy: 'relevance'
  };

  let searchTimer = null;

  async function init() {
    FoodFusion.initCommon('home');
    await Promise.all([loadCities(), loadCategories(), loadRestaurants()]);
    renderGoldBanner();
    bindEvents();
  }

  function bindEvents() {
    const citySel = document.getElementById('city-select');
    citySel.addEventListener('change', () => {
      state.city = citySel.value;
      loadRestaurants();
    });

    const sortSel = document.getElementById('sort-select');
    sortSel.addEventListener('change', () => {
      state.sortBy = sortSel.value;
      loadRestaurants();
    });

    const searchInput = document.getElementById('global-search-input');
    const dropdown = document.getElementById('search-dropdown');

    searchInput.addEventListener('input', () => {
      const val = searchInput.value.trim();
      state.search = val;
      clearTimeout(searchTimer);
      searchTimer = setTimeout(async () => {
        loadRestaurants();
        if (val.length >= 2) {
          await runAutocomplete(val);
        } else {
          dropdown.classList.remove('open');
        }
      }, 220);
    });

    document.addEventListener('click', (e) => {
      if (!e.target.closest('.hero-search-bar')) {
        dropdown.classList.remove('open');
      }
    });

    window.onFoodFusionAuthChange = () => {
      loadRestaurants();
      renderGoldBanner();
    };
  }

  async function loadCities() {
    try {
      const cities = await FoodFusion.apiFetch('/api/restaurants/cities');
      const sel = document.getElementById('city-select');
      cities.forEach(c => {
        const opt = document.createElement('option');
        opt.value = c;
        opt.textContent = c;
        sel.appendChild(opt);
      });
    } catch (e) {
      console.error(e);
    }
  }

  async function loadCategories() {
    try {
      const cats = await FoodFusion.apiFetch('/api/restaurants/categories');
      const strip = document.getElementById('category-strip');
      strip.innerHTML = cats.map(cat => `
        <div class="category-chip" data-cat="${FoodFusion.escapeHtml(cat.name)}" onclick="Home.selectCategory('${FoodFusion.escapeHtml(cat.name)}')">
          <img ${FoodFusion.imgProps(cat.imageUrl, cat.name)} />
          <span>${FoodFusion.escapeHtml(cat.name)}</span>
        </div>
      `).join('');
    } catch (e) {
      console.error(e);
    }
  }

  async function runAutocomplete(q) {
    const dropdown = document.getElementById('search-dropdown');
    try {
      const res = await FoodFusion.apiFetch(`/api/restaurants/search?q=${encodeURIComponent(q)}`);
      if ((!res.restaurants || res.restaurants.length === 0) && (!res.dishes || res.dishes.length === 0)) {
        dropdown.innerHTML = `<div style="padding:16px;font-size:14px;color:var(--text-secondary);">No matching restaurants or dishes found for "${FoodFusion.escapeHtml(q)}"</div>`;
        dropdown.classList.add('open');
        return;
      }

      let html = '';
      if (res.restaurants.length > 0) {
        html += `<div class="search-section-title">Restaurants</div>`;
        html += res.restaurants.map(r => `
          <a href="/restaurant.html?id=${r.id}" class="search-item">
            <img ${FoodFusion.imgProps(r.imageUrl, r.name)} />
            <div style="flex:1;">
              <div style="font-weight:700;font-size:14px;">${FoodFusion.escapeHtml(r.name)}</div>
              <div style="font-size:12px;color:var(--text-secondary);">${FoodFusion.escapeHtml(r.locality)}, ${FoodFusion.escapeHtml(r.city)} · ${r.deliveryTimeMins} mins</div>
            </div>
            <span class="rating-badge">${r.rating} ★</span>
          </a>
        `).join('');
      }
      if (res.dishes.length > 0) {
        html += `<div class="search-section-title">Dishes</div>`;
        html += res.dishes.map(d => `
          <a href="/restaurant.html?id=${d.restaurantId}" class="search-item">
            <img ${FoodFusion.imgProps(d.imageUrl, d.name)} />
            <div style="flex:1;">
              <div style="font-weight:700;font-size:14px;display:flex;align-items:center;gap:6px;">
                <span class="veg-mark ${d.veg ? '' : 'nonveg'}"></span>
                ${FoodFusion.escapeHtml(d.name)}
              </div>
              <div style="font-size:12px;color:var(--text-secondary);">from ${FoodFusion.escapeHtml(d.restaurantName)} · ₹${d.price}</div>
            </div>
          </a>
        `).join('');
      }
      dropdown.innerHTML = html;
      dropdown.classList.add('open');
    } catch (e) {
      console.error(e);
    }
  }

  async function loadRestaurants() {
    const params = new URLSearchParams();
    if (state.city) params.set('city', state.city);
    if (state.cuisine) params.set('cuisine', state.cuisine);
    if (state.search) params.set('search', state.search);
    if (state.pureVeg) params.set('pureVeg', 'true');
    if (state.minRating) params.set('minRating', String(state.minRating));
    if (state.hasOffer) params.set('hasOffer', 'true');
    if (state.maxDeliveryMins) params.set('maxDeliveryMins', String(state.maxDeliveryMins));
    if (state.sortBy) params.set('sortBy', state.sortBy);

    updateFilterPills();

    const grid = document.getElementById('restaurant-grid');
    try {
      let list = await FoodFusion.apiFetch(`/api/restaurants?${params.toString()}`);
      renderTopBrands(list);
      if (state.mode === 'dining') {
        list = list.filter(r => r.diningAvailable);
      } else if (state.mode === 'gold') {
        list = list.filter(r => r.goldPartner);
      }
      const cityLabel = state.city ? ` in ${state.city}` : ' across India';
      const cuisineLabel = state.cuisine ? `${state.cuisine} ` : '';
      const modePrefix = state.mode === 'dining' ? 'Dining & Table Booking ' : (state.mode === 'gold' ? 'Food Fusion Gold Partner ' : 'Delivery ');
      document.getElementById('restaurants-heading').textContent = `${cuisineLabel}${modePrefix}Restaurants${cityLabel}`;
      document.getElementById('restaurants-count').textContent = `${list.length} restaurant${list.length === 1 ? '' : 's'} available`;

      if (list.length === 0) {
        grid.innerHTML = `
          <div style="grid-column:1/-1;text-align:center;padding:56px 20px;">
            <div style="font-size:48px;margin-bottom:10px;">🍽️</div>
            <h3 style="font-size:20px;font-weight:700;margin-bottom:8px;">No restaurants matched your filters</h3>
            <p style="color:var(--text-secondary);margin-bottom:16px;">Try clearing a filter or searching for another cuisine.</p>
            <button class="btn-primary" onclick="Home.clearFilters()">Reset Filters</button>
          </div>`;
        return;
      }

      grid.innerHTML = list.map(r => `
        <article class="restaurant-card" onclick="window.location.href='/restaurant.html?id=${r.id}${state.mode === 'dining' ? '#book-table' : ''}'">
          <div class="restaurant-thumb">
            <img ${FoodFusion.imgProps(r.imageUrl, r.name)} />
            ${r.goldPartner ? '<span class="promoted-tag" style="background:linear-gradient(135deg,#F59E0B,#D97706);color:#18181B;font-weight:800;">👑 GOLD</span>' : (r.promoted ? '<span class="promoted-tag">Promoted</span>' : '')}
            ${r.offerText ? `<span class="offer-ribbon">${FoodFusion.escapeHtml(r.offerText)}</span>` : ''}
            <span class="eta-pill">${state.mode === 'dining' ? '🍽️ Table Open' : r.deliveryTimeMins + ' min'}</span>
            <button class="fav-heart-btn ${r.favorite ? 'active' : ''}" title="Save to favorites"
              onclick="event.stopPropagation(); Home.toggleFavorite(${r.id}, this)">
              ${r.favorite ? '♥' : '♡'}
            </button>
          </div>
          <div class="restaurant-body">
            <div class="restaurant-row">
              <h3 class="restaurant-name">${FoodFusion.escapeHtml(r.name)}</h3>
              <span class="rating-badge">${r.rating.toFixed(1)} ★</span>
            </div>
            <div class="restaurant-row">
              <span class="restaurant-cuisines">${FoodFusion.escapeHtml(r.cuisines)}</span>
              <span class="restaurant-cost">₹${r.costForTwo} for two</span>
            </div>
            <div class="restaurant-footer">
              <span>📍 ${FoodFusion.escapeHtml(r.locality)}, ${FoodFusion.escapeHtml(r.city)}</span>
              ${state.mode === 'dining'
                ? '<span style="color:var(--foodfusion-red-dark);font-weight:700;">Book Table →</span>'
                : (r.pureVeg
                  ? '<span class="pure-veg-pill">🟢 Pure Veg</span>'
                  : `<span>${r.open ? '🟢 Open now' : '🔴 Closed'}</span>`)}
            </div>
          </div>
        </article>
      `).join('');
    } catch (e) {
      grid.innerHTML = `<p style="color:#DC2626;">Failed to load restaurants: ${FoodFusion.escapeHtml(e.message)}</p>`;
    }
  }

  function selectCategory(catName) {
    state.cuisine = state.cuisine === catName ? '' : catName;
    document.querySelectorAll('.category-chip').forEach(el => {
      el.classList.toggle('active', el.dataset.cat === state.cuisine);
    });
    loadRestaurants();
  }

  function toggleFilter(key) {
    if (key === 'pureVeg') state.pureVeg = !state.pureVeg;
    if (key === 'rating') state.minRating = state.minRating ? null : 4.5;
    if (key === 'hasOffer') state.hasOffer = !state.hasOffer;
    if (key === 'fast') state.maxDeliveryMins = state.maxDeliveryMins ? null : 25;
    loadRestaurants();
  }

  function applyCollection(type) {
    clearFilters(false);
    if (type === 'trending') {
      state.minRating = 4.5;
      state.sortBy = 'rating';
    } else if (type === 'pureVeg') {
      state.pureVeg = true;
    } else if (type === 'fast') {
      state.maxDeliveryMins = 25;
      state.sortBy = 'deliveryTime';
    } else if (type === 'offers') {
      state.hasOffer = true;
    }
    document.getElementById('sort-select').value = state.sortBy;
    loadRestaurants();
    document.getElementById('restaurants-heading').scrollIntoView({ behavior: 'smooth' });
  }

  function clearFilters(reload = true) {
    state.cuisine = '';
    state.search = '';
    state.pureVeg = false;
    state.minRating = null;
    state.hasOffer = false;
    state.maxDeliveryMins = null;
    state.sortBy = 'relevance';
    document.getElementById('global-search-input').value = '';
    document.getElementById('sort-select').value = 'relevance';
    document.querySelectorAll('.category-chip').forEach(el => el.classList.remove('active'));
    if (reload) loadRestaurants();
  }

  function updateFilterPills() {
    document.getElementById('pill-pureVeg').classList.toggle('active', state.pureVeg);
    document.getElementById('pill-rating').classList.toggle('active', !!state.minRating);
    document.getElementById('pill-offer').classList.toggle('active', state.hasOffer);
    document.getElementById('pill-fast').classList.toggle('active', !!state.maxDeliveryMins);
    const anyActive = state.cuisine || state.search || state.pureVeg || state.minRating || state.hasOffer || state.maxDeliveryMins || state.city;
    document.getElementById('pill-clear').style.display = anyActive ? 'inline-flex' : 'none';
  }

  async function toggleFavorite(restaurantId, btn) {
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      FoodFusion.showToast('Sign in to bookmark your favorite restaurants');
      return;
    }
    try {
      const res = await FoodFusion.apiFetch(`/api/user/favorites/${restaurantId}`, { method: 'POST' });
      btn.classList.toggle('active', res.favorite);
      btn.textContent = res.favorite ? '♥' : '♡';
      FoodFusion.showToast(res.favorite ? 'Added to favorites!' : 'Removed from favorites');
    } catch (e) {
      FoodFusion.showToast(e.message, 'error');
    }
  }

  function renderTopBrands(list) {
    const strip = document.getElementById('brands-strip');
    if (!strip || strip.dataset.loaded) return;
    strip.dataset.loaded = '1';
    strip.innerHTML = list.slice(0, 7).map(r => `
      <a href="/restaurant.html?id=${r.id}" class="brand-item">
        <img ${FoodFusion.imgProps(r.imageUrl, r.name)} />
        <div style="font-size:14px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${FoodFusion.escapeHtml(r.name)}</div>
        <div style="font-size:12px;color:var(--text-secondary);">${r.deliveryTimeMins} min</div>
      </a>
    `).join('');
  }

  function setMode(mode) {
    state.mode = mode;
    ['delivery', 'dining', 'gold'].forEach(m => {
      document.getElementById(`mode-tab-${m}`)?.classList.toggle('active', m === mode);
    });
    document.getElementById('gold-banner-section').style.display = mode === 'gold' ? 'block' : 'none';
    renderGoldBanner();
    loadRestaurants();
  }

  function renderGoldBanner() {
    const slot = document.getElementById('gold-cta-slot');
    if (!slot) return;
    const user = FoodFusion.getUser();
    if (user && user.goldMember) {
      slot.innerHTML = `<div style="background:rgba(36,150,63,0.2);border:1px solid #22C55E;color:#86EFAC;padding:12px 20px;border-radius:12px;font-weight:800;">✓ Food Fusion Gold Active</div>`;
    } else {
      slot.innerHTML = `<button class="btn-primary" style="background:linear-gradient(135deg,#F59E0B,#D97706);color:#18181B;padding:14px 24px;font-size:15px;" onclick="Home.activateGold()">Activate Gold · ₹199</button>`;
    }
  }

  async function activateGold() {
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      FoodFusion.showToast('Sign in to activate Food Fusion Gold');
      return;
    }
    try {
      const updated = await FoodFusion.apiFetch('/api/user/gold/subscribe', { method: 'POST' });
      localStorage.setItem('foodfusion_user', JSON.stringify(updated));
      FoodFusion.updateAuthNav();
      renderGoldBanner();
      FoodFusion.showToast('Welcome to Food Fusion Gold! Enjoy free delivery & Gold perks.', 'success');
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  return { init, selectCategory, toggleFilter, applyCollection, clearFilters, toggleFavorite, setMode, activateGold };
})();

document.addEventListener('DOMContentLoaded', Home.init);
