const Checkout = (() => {
  let cart = null;
  let addresses = [];
  let selectedAddressId = null;
  let tipAmount = 0;
  let appliedCoupon = null;
  let discountAmount = 0;

  async function init() {
    FoodFusion.initCommon('checkout');
    if (!FoodFusion.getToken()) {
      FoodFusion.openAuthModal('login');
      FoodFusion.showToast('Please sign in to checkout');
      window.onFoodFusionAuthChange = () => window.location.reload();
      return;
    }

    await Promise.all([loadCart(), loadAddresses(), loadWallet(), loadCoupons()]);
    bindForms();
  }

  function bindForms() {
    document.getElementById('new-addr-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const saved = await FoodFusion.apiFetch('/api/user/addresses', {
          method: 'POST',
          body: JSON.stringify({
            label: document.getElementById('addr-label').value,
            street: document.getElementById('addr-street').value,
            landmark: document.getElementById('addr-landmark').value,
            city: document.getElementById('addr-city').value,
            pincode: document.getElementById('addr-pin').value,
            isDefault: true
          })
        });
        addresses.unshift(saved);
        selectedAddressId = saved.id;
        document.getElementById('new-addr-form').reset();
        document.getElementById('new-addr-form').style.display = 'none';
        renderAddresses();
        FoodFusion.showToast('Address saved!', 'success');
      } catch (err) {
        FoodFusion.showToast(err.message, 'error');
      }
    });
  }

  async function loadWallet() {
    try {
      const me = await FoodFusion.apiFetch('/api/auth/me');
      document.getElementById('wallet-bal-hint').textContent = `Available balance: ₹${me.walletBalance.toFixed(2)}`;
    } catch (e) {
      console.error(e);
    }
  }

  async function loadAddresses() {
    addresses = await FoodFusion.apiFetch('/api/user/addresses');
    if (addresses.length > 0) {
      selectedAddressId = (addresses.find(a => a.isDefault) || addresses[0]).id;
    } else {
      document.getElementById('new-addr-form').style.display = 'block';
    }
    renderAddresses();
  }

  function renderAddresses() {
    const el = document.getElementById('address-list');
    if (addresses.length === 0) {
      el.innerHTML = `<p style="font-size:13px;color:var(--text-secondary);">No saved addresses yet. Add your delivery address below.</p>`;
      return;
    }
    el.innerHTML = addresses.map(a => `
      <label style="display:flex;align-items:flex-start;gap:10px;padding:12px;border:1.5px solid ${selectedAddressId === a.id ? 'var(--foodfusion-red)' : 'var(--border)'};background:${selectedAddressId === a.id ? 'var(--foodfusion-red-soft)' : '#FFF'};border-radius:10px;cursor:pointer;">
        <input type="radio" name="selectedAddr" value="${a.id}" ${selectedAddressId === a.id ? 'checked' : ''} onchange="Checkout.selectAddr(${a.id})" style="margin-top:4px;" />
        <div>
          <strong style="font-size:14px;">${FoodFusion.escapeHtml(a.label)}</strong>
          <div style="font-size:13px;color:var(--text-secondary);">${FoodFusion.escapeHtml(a.formatted)}</div>
        </div>
      </label>
    `).join('');
  }

  function selectAddr(id) {
    selectedAddressId = id;
    renderAddresses();
  }

  function toggleNewAddrForm() {
    const f = document.getElementById('new-addr-form');
    f.style.display = f.style.display === 'none' ? 'block' : 'none';
  }

  async function loadCart() {
    cart = await FoodFusion.getCartData();
    const emptyEl = document.getElementById('checkout-empty');
    const gridEl = document.getElementById('checkout-grid');
    if (!cart.items || cart.items.length === 0) {
      emptyEl.style.display = 'block';
      gridEl.style.display = 'none';
      return;
    }
    emptyEl.style.display = 'none';
    gridEl.style.display = 'grid';

    document.getElementById('checkout-rest-info').innerHTML = `
      <div style="font-size:17px;font-weight:800;">${FoodFusion.escapeHtml(cart.restaurantName)}</div>
      <div style="font-size:12px;color:var(--text-secondary);">${FoodFusion.escapeHtml(cart.restaurantLocality || '')} · Delivery in ~${cart.deliveryTimeMins || 30} mins</div>
    `;

    document.getElementById('checkout-items').innerHTML = cart.items.map(i => `
      <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;padding:8px 0;">
        <div style="display:flex;align-items:center;gap:8px;flex:1;">
          <span class="veg-mark ${i.veg ? '' : 'nonveg'}"></span>
          <span style="font-size:14px;font-weight:600;">${FoodFusion.escapeHtml(i.name)}</span>
        </div>
        <div class="qty-stepper" style="transform:scale(0.88);">
          <button onclick="Checkout.adjustItem(${i.menuItemId}, ${i.quantity - 1})">−</button>
          <span>${i.quantity}</span>
          <button onclick="Checkout.adjustItem(${i.menuItemId}, ${i.quantity + 1})">+</button>
        </div>
        <div style="font-weight:700;font-size:14px;min-width:52px;text-align:right;">₹${Math.round(i.price * i.quantity)}</div>
      </div>
    `).join('');

    renderBill();
  }

  async function adjustItem(menuItemId, newQty) {
    await FoodFusion.mutateCart({ menuItemId, restaurantId: cart.restaurantId, restaurantName: cart.restaurantName }, newQty, true);
    appliedCoupon = null;
    discountAmount = 0;
    document.getElementById('coupon-feedback').textContent = '';
    await loadCart();
  }

  async function loadCoupons() {
    try {
      const coupons = await FoodFusion.apiFetch('/api/coupons');
      document.getElementById('available-coupons').innerHTML = coupons.map(c => `
        <button type="button" class="filter-pill" style="font-size:11px;padding:4px 8px;" onclick="Checkout.quickCoupon('${c.code}')">
          ${c.code}
        </button>
      `).join('');
    } catch (e) {
      console.error(e);
    }
  }

  function quickCoupon(code) {
    document.getElementById('coupon-input').value = code;
    applyCoupon();
  }

  async function applyCoupon() {
    const code = document.getElementById('coupon-input').value.trim();
    const fb = document.getElementById('coupon-feedback');
    if (!code) return;
    try {
      const res = await FoodFusion.apiFetch(`/api/coupons/validate?code=${encodeURIComponent(code)}&subtotal=${cart.subtotal}`);
      if (res.valid) {
        appliedCoupon = res.code;
        discountAmount = res.discountAmount;
        fb.style.color = 'var(--foodfusion-green)';
        fb.textContent = '✓ ' + res.message;
      } else {
        appliedCoupon = null;
        discountAmount = 0;
        fb.style.color = '#DC2626';
        fb.textContent = res.message;
      }
      renderBill();
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
    }
  }

  function setTip(amount, btn) {
    tipAmount = amount;
    document.querySelectorAll('[data-tip]').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    renderBill();
  }

  function renderBill() {
    const user = FoodFusion.getUser();
    const isGold = user && user.goldMember;
    const goldExtra = (isGold && cart.subtotal >= 299) ? 40 : 0;
    const total = Math.max(0, cart.subtotal + cart.deliveryFee + cart.platformFee + cart.taxAmount + tipAmount - discountAmount - goldExtra);
    document.getElementById('bill-breakdown').innerHTML = `
      ${isGold ? `<div style="background:#FEF3C7;color:#92400E;padding:8px 12px;border-radius:8px;font-size:12px;font-weight:700;margin-bottom:10px;">👑 Food Fusion Gold Active: Free Delivery${goldExtra > 0 ? ' + ₹40 Gold Savings applied!' : ''}</div>` : ''}
      <div class="bill-row"><span>Item Total</span><span>₹${cart.subtotal.toFixed(2)}</span></div>
      <div class="bill-row"><span>Delivery Partner Fee</span><span>${cart.deliveryFee === 0 ? '<strong style="color:var(--foodfusion-green);">FREE</strong>' : '₹' + cart.deliveryFee.toFixed(2)}</span></div>
      <div class="bill-row"><span>Platform Fee</span><span>₹${cart.platformFee.toFixed(2)}</span></div>
      <div class="bill-row"><span>GST &amp; Restaurant Charges (5%)</span><span>₹${cart.taxAmount.toFixed(2)}</span></div>
      ${tipAmount > 0 ? `<div class="bill-row"><span>Delivery Partner Tip</span><span>₹${tipAmount.toFixed(2)}</span></div>` : ''}
      ${discountAmount > 0 ? `<div class="bill-row" style="color:var(--foodfusion-green);font-weight:700;"><span>Promo Discount (${appliedCoupon})</span><span>−₹${discountAmount.toFixed(2)}</span></div>` : ''}
      ${goldExtra > 0 ? `<div class="bill-row" style="color:#B45309;font-weight:700;"><span>👑 Food Fusion Gold Discount</span><span>−₹${goldExtra.toFixed(2)}</span></div>` : ''}
      <div class="bill-row total"><span>To Pay</span><span>₹${total.toFixed(2)}</span></div>
    `;
    document.getElementById('place-order-btn').textContent = `Place Order · ₹${total.toFixed(2)}`;
  }

  async function placeOrder() {
    if (!selectedAddressId) {
      FoodFusion.showToast('Please add and select a delivery address first.', 'error');
      return;
    }
    const paymentMethod = document.querySelector('input[name="paymentMethod"]:checked').value;
    const btn = document.getElementById('place-order-btn');
    btn.disabled = true;
    btn.textContent = 'Placing your order...';

    try {
      const order = await FoodFusion.apiFetch('/api/orders', {
        method: 'POST',
        body: JSON.stringify({
          addressId: selectedAddressId,
          paymentMethod,
          couponCode: appliedCoupon,
          tipAmount,
          cookingInstructions: document.getElementById('cooking-notes').value.trim()
        })
      });
      await FoodFusion.refreshCartBadge();
      FoodFusion.showToast(`Order ${order.orderNumber} placed!`, 'success');
      window.location.href = `/orders.html?track=${order.id}`;
    } catch (err) {
      FoodFusion.showToast(err.message, 'error');
      btn.disabled = false;
      renderBill();
    }
  }

  return { init, selectAddr, toggleNewAddrForm, adjustItem, quickCoupon, applyCoupon, setTip, placeOrder };
})();

document.addEventListener('DOMContentLoaded', Checkout.init);
