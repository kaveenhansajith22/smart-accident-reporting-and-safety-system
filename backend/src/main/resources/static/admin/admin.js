// Shared by the admin pages (owner: Member A): checks the user is an ADMIN and fills in the menu and top bar.
// Load auth.js and api.js before this file.
const AdminShell = (() => {
  const LINKS = [
    { key: "dashboard", href: "/admin/index.html", label: "Dashboard" },
    { key: "services", href: "/admin/services.html", label: "Service accounts" },
    { key: "volunteers", href: "/admin/volunteers.html", label: "Volunteer applications" },
  ];

  // Returns the logged-in admin, or null (then the browser is already being sent elsewhere).
  // This check only improves the experience. The server refuses non-admins anyway.
  function start(activeKey, pageTitle) {
    const user = Auth.requireRole("ADMIN");
    if (!user) return null;

    const nav = document.getElementById("nav");
    LINKS.forEach((link) => {
      const a = document.createElement("a");
      a.href = link.href;
      a.textContent = link.label;
      if (link.key === activeKey) a.classList.add("active");
      nav.appendChild(a);
    });

    document.getElementById("page-title").textContent = pageTitle;
    document.getElementById("user-name").textContent = user.name;
    document.getElementById("logout").addEventListener("click", () => Auth.logout());
    return user;
  }

  return { start };
})();