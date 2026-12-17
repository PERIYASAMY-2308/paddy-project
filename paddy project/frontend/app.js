// Change if the backend runs elsewhere.
const API = "http://localhost:8080/api";
const state = { token: sessionStorage.getItem("pdyToken"), mobile: null, center: null, slots: [], slot: null };

const $ = (s) => document.querySelector(s);
const alertBox = $("#alert");

function showAlert(msg, ok = false) {
  alertBox.textContent = msg; alertBox.className = "alert" + (ok ? " ok" : ""); alertBox.hidden = !msg;
}
function goto(step) {
  for (let i = 1; i <= 5; i++) {
    $("#step-" + i).hidden = i !== step;
    const li = document.querySelector(`.steps li[data-step="${i}"]`);
    li.className = i < step ? "done" : i === step ? "active" : "";
  }
  showAlert("");
  window.scrollTo(0, 0);
}
function fieldErrors(form, errors = {}) {
  form.querySelectorAll(".err").forEach((e) => (e.textContent = errors[e.dataset.for] || ""));
  form.querySelectorAll("input,select,textarea").forEach((el) => el.classList.toggle("invalid", !!errors[el.name || el.id]));
}
async function api(path, opts = {}) {
  const headers = opts.headers || {};
  if (state.token) headers.Authorization = "Bearer " + state.token;
  if (opts.json) { headers["Content-Type"] = "application/json"; opts.body = JSON.stringify(opts.json); }
  let res;
  try { res = await fetch(API + path, { ...opts, headers }); }
  catch { throw { error: "Cannot reach server. Check your connection." }; }
  const data = await res.json().catch(() => ({}));
  if (res.status === 401) { sessionStorage.removeItem("pdyToken"); state.token = null; goto(1); }
  if (!res.ok) throw { status: res.status, ...data };
  return data;
}
async function busy(btn, fn) {
  btn.disabled = true;
  try { await fn(); } catch (e) { showAlert(e.error || "Something went wrong"); if (e.fields) throw e; }
  finally { btn.disabled = false; }
}
const fmtDate = (d) => new Date(d + "T00:00").toLocaleDateString("en-IN", { weekday: "short", day: "numeric", month: "short" });
const fmtTime = (t) => t.slice(0, 5);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/* ---------- 1. Mobile + OTP ---------- */
$("#mobile-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const mobile = $("#mobile").value.trim();
  if (!/^[6-9]\d{9}$/.test(mobile)) return fieldErrors(e.target, { mobile: "Enter a valid 10-digit mobile number" });
  fieldErrors(e.target);
  busy(e.submitter, async () => {
    const r = await api("/auth/request-otp", { method: "POST", json: { mobile } });
    state.mobile = mobile;
    $("#mobile-form").hidden = true; $("#otp-form").hidden = false;
    const dev = $("#dev-otp");
    dev.hidden = !r.devOtp;
    if (r.devOtp) dev.textContent = `DEVELOPMENT MODE – mock OTP: ${r.devOtp} (not real SMS security)`;
    showAlert("OTP sent to +91 " + mobile, true);
    $("#otp").focus();
  });
});
$("#change-mobile").onclick = () => { $("#otp-form").hidden = true; $("#mobile-form").hidden = false; showAlert(""); };
$("#otp-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const otp = $("#otp").value.trim();
  if (!/^\d{6}$/.test(otp)) return fieldErrors(e.target, { otp: "Enter the 6-digit OTP" });
  fieldErrors(e.target);
  busy(e.submitter, async () => {
    const r = await api("/auth/verify-otp", { method: "POST", json: { mobile: state.mobile, otp } });
    state.token = r.token; sessionStorage.setItem("pdyToken", r.token);
    openRegistration(r.farmer);
  });
});

/* ---------- 2. Registration ---------- */
const regForm = $("#reg-form");
function openRegistration(f) {
  state.mobile = f.mobile;
  for (const k of ["fullName", "state", "district", "village", "address", "farmerGovId", "bankHolderName", "ifsc"])
    regForm.elements[k].value = f[k] || "";
  regForm.elements.mobile.value = "+91 " + f.mobile;
  regForm.elements.bankAccountNo.value = f.bankAccountMasked || "";
  $("#doc-status").textContent = f.hasDocument ? "A document is already on file. Upload again to replace." : "";
  goto(2);
}
function validateReg(fd) {
  const v = (k) => (fd.get(k) || "").toString().trim();
  const e = {};
  if (!/^[\p{L} .'-]{2,100}$/u.test(v("fullName"))) e.fullName = "Enter a valid full name";
  if (!v("state")) e.state = "Select a state";
  if (v("district").length < 2) e.district = "Enter district";
  if (v("village").length < 2) e.village = "Enter village";
  if (v("address").length < 5) e.address = "Enter address (min 5 characters)";
  if (!/^[A-Za-z0-9/-]{4,30}$/.test(v("farmerGovId"))) e.farmerGovId = "Enter a valid farmer ID";
  if (!/^[\p{L} .'-]{2,100}$/u.test(v("bankHolderName"))) e.bankHolderName = "Enter account holder name";
  if (!/^(\d{9,18}|XXXX\d{4})$/.test(v("bankAccountNo"))) e.bankAccountNo = "Account number must be 9-18 digits";
  if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(v("ifsc").toUpperCase())) e.ifsc = "Enter a valid IFSC (e.g. SBIN0001234)";
  const doc = fd.get("document");
  if (doc && doc.size) {
    if (!["application/pdf", "image/jpeg", "image/png"].includes(doc.type)) e.document = "Only PDF, JPG or PNG allowed";
    else if (doc.size > 5 * 1024 * 1024) e.document = "File must be under 5 MB";
  }
  return e;
}
regForm.addEventListener("submit", (e) => {
  e.preventDefault();
  const fd = new FormData(regForm);
  fd.delete("mobile");
  if (!fd.get("document")?.size) fd.delete("document");
  const errors = validateReg(fd);
  fieldErrors(regForm, errors);
  if (Object.keys(errors).length) return showAlert("Please fix the highlighted fields");
  busy(e.submitter, async () => {
    await api("/farmer/me", { method: "POST", body: fd });
    await loadCenters();
  }).catch((err) => fieldErrors(regForm, err.fields));
});

/* ---------- 3. Centers ---------- */
async function loadCenters() {
  const list = await api("/centers");
  const box = $("#centers");
  box.innerHTML = list.length ? "" : '<p class="muted">No active procurement centers right now.</p>';
  list.forEach((c) => {
    const b = document.createElement("button");
    b.type = "button"; b.className = "option";
    b.innerHTML = `<span><strong>${esc(c.name)}</strong><small>${esc(c.location)}</small>
      <small>Open ${fmtDate(c.startDate)} – ${fmtDate(c.endDate)}</small></span><span class="badge">Select</span>`;
    b.onclick = () => selectCenter(c);
    box.appendChild(b);
  });
  goto(3);
}

/* ---------- 4. Slots ---------- */
async function selectCenter(c) {
  state.center = c; state.slot = null;
  $("#center-label").textContent = `${c.name} · ${c.location}`;
  $("#alts").hidden = true; $("#confirm-box").hidden = true;
  try { state.slots = await api(`/centers/${c.id}/slots`); } catch (e) { return showAlert(e.error); }
  const dates = [...new Set(state.slots.map((s) => s.date))];
  const chips = $("#dates"); chips.innerHTML = "";
  dates.forEach((d, i) => {
    const b = document.createElement("button");
    b.type = "button"; b.className = "chip"; b.textContent = fmtDate(d);
    b.onclick = () => { chips.querySelectorAll(".chip").forEach((x) => x.classList.remove("selected")); b.classList.add("selected"); renderSlots(d); };
    chips.appendChild(b);
    if (i === 0) setTimeout(() => b.click());
  });
  if (!dates.length) $("#slots").innerHTML = '<p class="muted">No upcoming slots at this center.</p>';
  goto(4);
}
function slotButton(s, showDate = false) {
  const b = document.createElement("button");
  b.type = "button"; b.className = "option";
  const cls = s.remaining === 0 ? "full" : s.remaining <= 5 ? "low" : "";
  b.innerHTML = `<span><strong>${showDate ? fmtDate(s.date) + " · " : ""}${fmtTime(s.start)} – ${fmtTime(s.end)}</strong></span>
    <span class="badge ${cls}">${s.remaining === 0 ? "Full" : s.remaining + " of " + s.capacity + " left"}</span>`;
  b.onclick = () => pickSlot(s, b);
  return b;
}
function renderSlots(date) {
  const box = $("#slots"); box.innerHTML = "";
  state.slots.filter((s) => s.date === date).forEach((s) => box.appendChild(slotButton(s)));
  $("#confirm-box").hidden = true;
}
function showAlternatives(alts) {
  const box = $("#alt-list"); box.innerHTML = "";
  $("#alts").hidden = false;
  if (!alts.length) box.innerHTML = '<p class="muted">No other slots available at this center. Try another center.</p>';
  alts.forEach((s) => box.appendChild(slotButton(s, true)));
}
function pickSlot(s, btn) {
  document.querySelectorAll("#slots .option, #alt-list .option").forEach((x) => x.classList.remove("selected"));
  btn.classList.add("selected");
  if (s.remaining === 0) {
    state.slot = null; $("#confirm-box").hidden = true;
    showAlert("This slot is full. Please choose one of the alternatives below.");
    return showAlternatives(state.slots.filter((x) => x.remaining > 0).slice(0, 6));
  }
  showAlert("");
  state.slot = s;
  $("#confirm-text").textContent = `${state.center.name} on ${fmtDate(s.date)}, ${fmtTime(s.start)}–${fmtTime(s.end)}`;
  $("#confirm-box").hidden = false;
}
$("#confirm-btn").onclick = (e) => busy(e.target, async () => {
  try {
    const b = await api("/bookings", { method: "POST", json: { slotId: state.slot.id } });
    showToken(b);
  } catch (err) {
    if (err.code === "SLOT_FULL") { $("#confirm-box").hidden = true; showAlternatives(err.alternatives || []); }
    throw err;
  }
});
document.querySelectorAll("[data-back]").forEach((b) => (b.onclick = async () => {
  const n = +b.dataset.back;
  if (n === 2) openRegistration(await api("/farmer/me")); else loadCenters();
}));

/* ---------- 5. Token ---------- */
function showToken(b) {
  $("#token-id").textContent = b.tokenId;
  $("#qr").innerHTML = "";
  if (window.QRCode) new QRCode($("#qr"), { text: b.qrPayload, width: 180, height: 180 });
  $("#token-details").innerHTML = [
    ["Farmer", b.farmerName], ["Mobile", "+91 " + b.mobile], ["Center", b.center],
    ["Location", b.location], ["Date", fmtDate(b.date)], ["Time", fmtTime(b.start) + " – " + fmtTime(b.end)], ["Status", b.status],
  ].map(([k, v]) => `<dt>${k}</dt><dd>${esc(v)}</dd>`).join("");
  goto(5);
}

/* ---------- Resume session ---------- */
if (state.token) api("/farmer/me").then((f) => (f.complete ? (state.mobile = f.mobile, loadCenters()) : openRegistration(f))).catch(() => {});
