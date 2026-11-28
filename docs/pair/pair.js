const SCOPES = [
  "user-read-playback-state",
  "user-modify-playback-state",
  "user-read-currently-playing",
  "playlist-read-private",
  "playlist-read-collaborative",
  "user-library-read",
  "user-library-modify",
  "user-follow-read",
  "user-read-recently-played",
  "user-top-read",
].join(" ");

const STORAGE_CLIENT = "lp_spotify_client_id";

function sha256(bytes) {
  return crypto.subtle.digest("SHA-256", bytes);
}

function base64Url(buf) {
  const bin = String.fromCharCode(...new Uint8Array(buf));
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function pkceChallenge(verifier) {
  const data = new TextEncoder().encode(verifier);
  const hash = await sha256(data);
  return base64Url(hash);
}

function randomVerifier() {
  const bytes = crypto.getRandomValues(new Uint8Array(32));
  return base64Url(bytes);
}

function redirectUri() {
  return `${location.origin}${location.pathname}`;
}

function setStatus(text) {
  document.getElementById("status").textContent = text;
}

function renderQr(json) {
  const qr = qrcode(0, "M");
  qr.addData(json);
  qr.make();
  const el = document.getElementById("qr");
  el.innerHTML = "";
  const size = 8;
  const canvas = document.createElement("canvas");
  const modules = qr.getModuleCount();
  canvas.width = canvas.height = modules * size;
  const ctx = canvas.getContext("2d");
  ctx.fillStyle = "#fff";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.fillStyle = "#000";
  for (let r = 0; r < modules; r++) {
    for (let c = 0; c < modules; c++) {
      if (qr.isDark(r, c)) ctx.fillRect(c * size, r * size, size, size);
    }
  }
  el.appendChild(canvas);
  document.getElementById("scan-hint").hidden = false;
}

function loadClientId() {
  // Do not accept client_id from the URL query — that eases phishing via crafted links.
  const field = document.getElementById("client_id");
  const stored = localStorage.getItem(STORAGE_CLIENT);
  field.value = (stored || "").trim();
}

function saveClientId(id) {
  localStorage.setItem(STORAGE_CLIENT, id);
}

async function startConnect() {
  const clientId = document.getElementById("client_id").value.trim().toLowerCase();
  if (!/^[0-9a-f]{32}$/.test(clientId)) {
    setStatus("Enter a valid 32-character client ID.");
    return;
  }
  saveClientId(clientId);
  const verifier = randomVerifier();
  const challenge = await pkceChallenge(verifier);
  const state = randomVerifier();
  sessionStorage.setItem("pkce_verifier", verifier);
  sessionStorage.setItem("oauth_state", state);
  sessionStorage.setItem("oauth_client_id", clientId);
  const auth = new URL("https://accounts.spotify.com/authorize");
  auth.searchParams.set("client_id", clientId);
  auth.searchParams.set("response_type", "code");
  auth.searchParams.set("redirect_uri", redirectUri());
  auth.searchParams.set("scope", SCOPES);
  auth.searchParams.set("code_challenge_method", "S256");
  auth.searchParams.set("code_challenge", challenge);
  auth.searchParams.set("state", state);
  location.href = auth.toString();
}

async function handleReturn() {
  const params = new URLSearchParams(location.search);
  if (!params.has("code") && !params.has("error")) return;
  if (params.get("error")) {
    setStatus(`Spotify denied access: ${params.get("error_description") || params.get("error")}`);
    return;
  }
  const state = params.get("state");
  const expected = sessionStorage.getItem("oauth_state");
  if (!state || state !== expected) {
    setStatus("State mismatch. Start again.");
    return;
  }
  const clientId = sessionStorage.getItem("oauth_client_id");
  const verifier = sessionStorage.getItem("pkce_verifier");
  if (!clientId || !verifier) {
    setStatus("Session expired. Connect again.");
    return;
  }
  const code = params.get("code");
  if (!code) {
    setStatus("Missing authorization code.");
    return;
  }
  try {
    // QR carries a short-lived, single-use auth code — never the refresh token.
    const payload = JSON.stringify({
      v: 2,
      client_id: clientId,
      code,
      code_verifier: verifier,
      redirect_uri: redirectUri(),
    });
    renderQr(payload);
    setStatus("Scan the QR code with Remote on your phone. The code expires quickly and works once.");
    history.replaceState({}, "", redirectUri());
  } catch (err) {
    setStatus(err.message || String(err));
  } finally {
    sessionStorage.removeItem("pkce_verifier");
    sessionStorage.removeItem("oauth_state");
    sessionStorage.removeItem("oauth_client_id");
  }
}

document.getElementById("redirect").textContent = redirectUri();
document.getElementById("copy-redirect").addEventListener("click", () => {
  navigator.clipboard.writeText(redirectUri());
  setStatus("Copied redirect URI.");
});
document.getElementById("connect").addEventListener("click", startConnect);
loadClientId();
handleReturn();
