// Shared login helpers (owner: Member A). Load this file BEFORE api.js on every page.
// The token is kept in localStorage. Security note for the viva: JavaScript can read
// localStorage, so a cross-site-scripting bug could steal the token. That is why we never put user
// text into a page with innerHTML (use textContent), and why the SERVER, not this file, enforces roles.
const Auth = (() => {
  const TOKEN_KEY = "roadsafe.token";
  const USER_KEY = "roadsafe.user";
  const LOGIN_PAGE = "/auth/login.html";

  // Where each role lands after login. Teammates: tell Member A if your page has another name.
  const HOME_PAGES = {
    CITIZEN: "/citizen/map.html",
    SERVICE: "/service/dashboard.html",
    ADMIN: "/admin/index.html",
  };

  // Storage can be blocked (private window, browser settings), so every access is wrapped
  function read(key) { try { return localStorage.getItem(key); } catch (e) { return null; } }
  function write(key, value) { try { localStorage.setItem(key, value); return true; } catch (e) { return false; } }
  function remove(key) { try { localStorage.removeItem(key); } catch (e) { /* nothing to do */ } }

  // Reads the expiry time inside the token. This is only a convenience so we do not send a dead token;
  // the server still checks the signature and expiry on every request.
  function isExpired(token) {
    try {
      const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
      return JSON.parse(atob(payload)).exp * 1000 <= Date.now();
    } catch (e) {
      return true;
    }
  }

  // Call with the object returned by POST /api/auth/login. Returns false if the browser blocked storage.
  function saveSession(loginResult) {
    const user = {
      role: loginResult.role,
      name: loginResult.name,
      userId: loginResult.userId,
      serviceId: loginResult.serviceId,
    };
    return write(TOKEN_KEY, loginResult.token) && write(USER_KEY, JSON.stringify(user));
  }

  function getToken() {
    const token = read(TOKEN_KEY);
    if (!token) return null;
    if (isExpired(token)) { clear(); return null; }
    return token;
  }

  // { role, name, userId, serviceId } or null
  function getUser() {
    if (!getToken()) return null;
    try { return JSON.parse(read(USER_KEY)); } catch (e) { return null; }
  }

  function isLoggedIn() { return getUser() !== null; }

  function clear() { remove(TOKEN_KEY); remove(USER_KEY); }

  function logout() {
    clear();
    window.location.replace(LOGIN_PAGE);
  }

  function homePageFor(role) { return HOME_PAGES[role] || LOGIN_PAGE; }

  function redirectByRole(role) { window.location.replace(homePageFor(role)); }

  // For the login and register pages: nothing to do here if the user is already logged in
  function redirectIfLoggedIn() {
    const user = getUser();
    if (user) redirectByRole(user.role);
  }

  // Put this at the top of every protected page, for example Auth.requireRole("CITIZEN").
  // This only improves the experience. The real protection is on the server.
  function requireRole(...roles) {
    const user = getUser();
    if (!user) { window.location.replace(LOGIN_PAGE); return null; }
    if (roles.length > 0 && !roles.includes(user.role)) { redirectByRole(user.role); return null; }
    return user;
  }

  return { saveSession, getToken, getUser, isLoggedIn, logout, redirectByRole, redirectIfLoggedIn, requireRole, homePageFor };
})();