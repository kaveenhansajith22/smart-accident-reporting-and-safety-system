// Shared helper for calling the backend (owner: Member A). Load auth.js first.
// Usage:  const accidents = await callApi("GET", "/api/accidents/mine");
//         await callApi("POST", "/api/accidents", { type: "COLLISION", ... });
// On an error it throws an ApiError whose message comes from the server's { "message": "..." }.

class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;   // 0 = could not reach the server
  }
}

async function callApi(method, url, body) {
  const headers = { Accept: "application/json" };

  const token = Auth.getToken();
  if (token) headers["Authorization"] = "Bearer " + token;

  const options = { method, headers };
  if (body !== undefined && body !== null) {
    headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(url, options);
  } catch (e) {
    throw new ApiError("Cannot reach the server. Check your connection and try again.", 0);
  }

  // Some answers have no body, so read the text first
  let data = null;
  const text = await response.text();
  if (text) {
    try { data = JSON.parse(text); } catch (e) { data = null; }
  }

  if (!response.ok) {
    // 401 on a normal call means the token is missing, expired or invalid: send the user to log in again.
    // The login and register calls themselves are excluded, because there 401 means "wrong password".
    if (response.status === 401 && token && !url.startsWith("/api/auth/")) {
      Auth.logout();
    }
    const message = (data && data.message) || "Something went wrong (error " + response.status + ")";
    throw new ApiError(message, response.status);
  }

  return data;
}