const API = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";
const PROFILE_KEY = "poolpro_user";

// Tokeni su u HttpOnly kolačićima koje JavaScript ne može pročitati.
// Ovdje se pamti samo da li je korisnik prijavljen, da bi se na 401 pokušalo osvježavanje.
let sessionActive = false;

export function setSessionActive(value) {
  sessionActive = Boolean(value);
}

function expireSession() {
  sessionActive = false;
  localStorage.removeItem(PROFILE_KEY);
  window.dispatchEvent(new Event("poolpro:session-expired"));
}

let refreshPromise = null;

async function requestRefresh() {
  // refresh kolačić preglednik šalje sam (credentials: "include")
  const res = await fetch(`${API}/auth/refresh`, { method: "POST", credentials: "include" });
  return res.ok;
}

// Jedno osvježavanje odjednom u kartici; Web Locks API isto radi i između kartica,
// jer dijele isti kolačić (dva istovremena refresha bi pokrenula zaštitu od krađe)
function refreshSession() {
  if (!refreshPromise) {
    const run = () => requestRefresh().catch(() => false);
    const pending = navigator.locks ? navigator.locks.request("poolpro-refresh", run) : run();
    refreshPromise = Promise.resolve(pending).finally(() => {
      refreshPromise = null;
    });
  }
  return refreshPromise;
}

export async function apiFetch(path, options = {}) {
  const isFormData = options.body instanceof FormData;
  const hasBody = options.body !== undefined && options.body !== null;

  const send = () =>
    fetch(`${API}${path}`, {
      ...options,
      credentials: "include",
      headers: {
        ...(hasBody && !isFormData ? { "Content-Type": "application/json" } : {}),
        ...options.headers,
      },
    });

  let res = await send();

  if (res.status === 401 && sessionActive) {
    if (await refreshSession()) {
      res = await send();
    } else {
      expireSession();
    }
  }

  const text = await res.text();
  let payload = null;

  try {
    payload = text ? JSON.parse(text) : null;
  } catch {
    payload = text;
  }

  if (!res.ok) {
    const fieldErrors =
      payload && typeof payload === "object" && payload.fieldErrors
        ? Object.values(payload.fieldErrors).join(" ")
        : null;
    const message = fieldErrors || payload?.message || payload || res.statusText || `HTTP ${res.status}`;
    throw new Error(message);
  }

  return payload;
}

// Povlači sve stranice paginirane liste (po 100) i vraća običan niz.
// Ako endpoint nije paginiran, vraća odgovor kakav jest.
export async function apiFetchAll(path, options = {}) {
  const separator = path.includes("?") ? "&" : "?";
  const all = [];

  for (let page = 0; page < 50; page += 1) {
    const res = await apiFetch(`${path}${separator}page=${page}&size=100`, options);

    if (!res || Array.isArray(res) || !Array.isArray(res.content)) {
      return res;
    }

    all.push(...res.content);
    if (res.last || res.content.length === 0) {
      break;
    }
  }

  return all;
}