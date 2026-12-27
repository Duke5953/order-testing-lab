'use strict';
const $ = id => document.getElementById(id);
let signedIn = false;
let busy = false;
let products = [];
const money = value => new Intl.NumberFormat('zh-CN', {style:'currency', currency:'CNY'}).format(value);
const productName = p => p.name === 'Notebook' ? '笔记本' : p.name;
function message(id, text, error = false) { $(id).textContent = text; $(id).classList.toggle('error', error); }
function element(tag, text, className) { const e = document.createElement(tag); if (text !== undefined) e.textContent = text; if (className) e.className = className; return e; }
function account(value, name) {
  signedIn = value;
  $('login-form').hidden = value; $('logout').hidden = !value;
  $('account-title').textContent = value ? '当前账号' : '登录账号';
  $('account-state').textContent = value ? (name ? `已登录：${name}` : '已登录，可下单和查看自己的订单。') : '登录后可下单和查看自己的订单。';
  if (!value) { $('order-list').replaceChildren(); message('order-message', '请先登录，再查看订单。'); }
  document.querySelectorAll('[data-buy]').forEach(b => b.disabled = busy || !value || b.dataset.sold === 'true');
}
async function request(path, options = {}) {
  const response = await fetch(path, {credentials:'same-origin', cache:'no-store', ...options});
  if (!response.ok) { const error = new Error('request'); error.status = response.status; throw error; }
  return response.status === 204 ? null : response.json();
}
async function write(path, body, form = false) {
  // Fetch a fresh masked session token before each mutation, including after login/logout.
  const csrf = await request('/api/csrf');
  return request(path, {method:'POST', headers:{[csrf.headerName]:csrf.token, ...(body ? {'Content-Type':form ? 'application/x-www-form-urlencoded' : 'application/json'} : {})}, body:body ? (form ? body.toString() : JSON.stringify(body)) : undefined});
}
function explain(error, login = false) {
  if (error.status === 401) { if (!login) account(false); return login ? '账号或密码不正确，请使用下方演示账号重试。' : '尚未登录或登录已过期，请重新登录后操作。'; }
  if (error.status === 403) return '本次操作未通过会话验证。请刷新页面、重新登录后重试。';
  if (error.status === 409) return '库存不足或订单状态已变化，请刷新库存和订单后再试。';
  if (error.status === 400) return '数量须为 1 到 100 的整数，请修改后重试。';
  if (error.status === 404) return '商品或订单已不存在，请刷新页面。';
  return '暂时无法连接服务。请确认服务窗口仍在运行，再点击刷新。';
}
async function action(button, task, messageId, login = false) {
  if (busy) return;
  busy = true;
  const label = button.textContent;
  document.querySelectorAll('button').forEach(b => b.disabled = true);
  button.textContent = '正在处理…';
  try { await task(); } catch (e) { message(messageId, explain(e, login), true); }
  finally { busy = false; button.textContent = label; document.querySelectorAll('button').forEach(b => b.disabled = b.dataset.cancelled === 'true'); account(signedIn, signedIn ? $('account-state').dataset.name : null); }
}
async function loadProducts() {
  products = await request('/api/products');
  $('product-list').replaceChildren();
  message('product-message', products.length ? '' : '暂无商品，稍后可刷新重试。');
  for (const p of products) {
    const article = element('article', undefined, 'product');
    const visual = element('div', undefined, 'product-visual');
    // A local, monochrome notebook illustration; no remote requests.
    if (p.name === 'Notebook') {
      const ns = 'http://www.w3.org/2000/svg'; const svg = document.createElementNS(ns, 'svg');
      svg.setAttribute('viewBox', '0 0 200 140'); svg.setAttribute('aria-hidden', 'true');
      for (const d of ['M49 18H153V126H49Z','M61 18V126','M77 42H133','M77 54H119','M43 32H55 M43 49H55 M43 66H55 M43 83H55 M43 100H55 M43 117H55']) { const path = document.createElementNS(ns, 'path'); path.setAttribute('d', d); path.setAttribute('fill', 'none'); path.setAttribute('stroke', 'currentColor'); path.setAttribute('stroke-width', '3'); svg.append(path); }
      visual.append(svg); article.append(visual);
    }
    const body = element('div', undefined, 'product-body');
    body.append(element('h3', productName(p)), element('p', `商品编号 ${p.id}`, 'product-id'), element('p', money(p.price), 'price'), element('p', `当前库存 ${p.stock} 件`, 'stock'));
    const form = element('form'); const row = element('div', undefined, 'purchase-row'); const qty = element('div', undefined, 'quantity');
    const label = element('label', '购买数量'); label.htmlFor = `quantity-${p.id}`;
    const input = element('input'); input.id = label.htmlFor; input.type = 'number'; input.min = '1'; input.max = '100'; input.step = '1'; input.value = '1'; input.required = true;
    qty.append(label, input);
    const total = element('div', undefined, 'purchase-total'); const amount = element('strong', money(p.price));
    const button = element('button', p.stock ? '下单' : '暂时缺货'); button.type = 'submit'; button.dataset.buy = ''; button.dataset.sold = String(p.stock <= 0); button.disabled = !signedIn || busy || p.stock <= 0;
    total.append(element('p', '合计'), amount, button); row.append(qty, total);
    const feedback = element('p', signedIn ? '无需付款，下单后可在下方取消。' : '请先登录后下单。', 'product-feedback'); feedback.id = `buy-message-${p.id}`; feedback.setAttribute('role','status');
    input.addEventListener('input', () => { const q = Number(input.value); amount.textContent = Number.isInteger(q) && q >= 1 && q <= 100 ? money(Math.round(Number(p.price)*100)*q/100) : '—'; });
    form.append(row, feedback); body.append(form); article.append(body); $('product-list').append(article);
    form.addEventListener('submit', event => { event.preventDefault(); const quantity = Number(input.value); if (!form.reportValidity()) return; action(button, async () => {
      const order = await write('/api/orders', {productId:p.id, quantity});
      message('order-message', `订单 ${order.id} 已创建，金额 ${money(order.total)}。`);
      // Never retry purchases automatically: a lost response may still mean success.
      await refreshAfterMutation(`订单 ${order.id} 已创建。`);
    }, feedback.id); });
  }
}
async function loadOrders(initial = false) {
  try {
    const orders = await request('/api/orders'); account(true, orders[0]?.owner);
    if (orders[0]?.owner) $('account-state').dataset.name = orders[0].owner;
    $('order-list').replaceChildren();
    message('order-message', orders.length ? '' : '还没有订单。选好数量后，点击「下单」。');
    for (const o of orders) {
      const row = element('article', undefined, 'order'); const title = element('div'); const p = products.find(p => p.id === o.productId);
      title.append(element('h3', `订单 ${o.id}`), element('p', `${p ? productName(p) : '商品'} · 商品编号 ${o.productId} · ${o.quantity} 件`));
      const status = element('p', o.status === 'CREATED' ? '已下单' : o.status === 'CANCELLED' ? '已取消' : '状态待确认', 'status');
      const cancel = element('button', o.status === 'CANCELLED' ? '已取消' : '取消订单', 'quiet'); cancel.type = 'button'; cancel.dataset.cancelled = String(o.status !== 'CREATED'); cancel.disabled = busy || o.status !== 'CREATED'; cancel.setAttribute('aria-label', `${cancel.textContent} ${o.id}`);
      cancel.addEventListener('click', () => action(cancel, async () => { await write(`/api/orders/${o.id}/cancel`); await refreshAfterMutation(`订单 ${o.id} 已取消，库存已恢复。`); }, 'order-message'));
      row.append(title, element('strong', money(o.total)), status, cancel); $('order-list').append(row);
    }
  } catch (e) { if (initial && e.status === 401) { account(false); return; } throw e; }
}
async function refreshAfterMutation(success) {
  const results = await Promise.allSettled([loadProducts(), loadOrders()]);
  message('order-message', success + (results.some(r => r.status === 'rejected') ? ' 列表刷新失败，请手动刷新确认，不要重复下单。' : ''), results.some(r => r.status === 'rejected'));
}
$('login-form').addEventListener('submit', event => { event.preventDefault(); action(event.submitter, async () => {
  const name = $('username').value.trim(); const body = new URLSearchParams({username:name, password:$('password').value});
  try { await write('/api/login', body, true); } finally { $('password').value = ''; }
  $('account-state').dataset.name = name; account(true, name); message('account-message','登录成功。'); await loadOrders(); await loadProducts();
}, 'account-message', true); });
$('logout').addEventListener('click', () => action($('logout'), async () => { await write('/api/logout'); delete $('account-state').dataset.name; account(false); message('account-message','已退出登录。'); }, 'account-message'));
$('refresh-products').addEventListener('click', () => action($('refresh-products'), loadProducts, 'product-message'));
$('refresh-orders').addEventListener('click', () => action($('refresh-orders'), () => loadOrders(), 'order-message'));
(async () => { try { await loadProducts(); } catch (e) { message('product-message', explain(e), true); } try { await loadOrders(true); } catch (e) { message('order-message', explain(e), true); } })();
