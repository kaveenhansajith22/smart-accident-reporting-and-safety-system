Auth.requireRole("CITIZEN"); // a volunteer is a citizen with an approved profile

const element = (id) => document.getElementById(id);

let online = false;
let socket = null;
let locationTimer = null;
let alertId = null;    // accident being offered
let acceptedId = null; // accident we are going to

// textContent (not innerHTML) keeps any text from running as code
function showMessage(text) {
    element("message").textContent = text;
}

// Runs an action and shows the server's error message if it fails
async function attempt(action) {
    try {
        await action();
    } catch (error) {
        showMessage(error.message);
    }
}

// Asking to be offline only succeeds for approved volunteers
async function checkApproval() {
    try {
        await callApi("PATCH", "/api/volunteers/availability?available=false");
        element("dutySection").hidden = false;
        showMessage("You are offline.");
    } catch (error) {
        if (error.status === 403) element("applySection").hidden = false;
        showMessage(error.message);
    }
}

function sendLocation() {
    const send = (latitude, longitude) =>
        attempt(() => callApi("PATCH", "/api/volunteers/location", { latitude, longitude }));

    if (element("demoLocation").checked) {
        send(7.209, 79.838); // Negombo test point
        return;
    }
    navigator.geolocation.getCurrentPosition(
        (position) => send(position.coords.latitude, position.coords.longitude),
        () => showMessage("Please allow location access."));
}

function connect() {
    const protocol = location.protocol === "https:" ? "wss://" : "ws://";
    socket = new WebSocket(protocol + location.host + "/ws/volunteer?token=" + Auth.getToken());
    socket.onmessage = (event) => showAlert(JSON.parse(event.data));
    socket.onclose = () => {
        if (online) setTimeout(() => { if (online) connect(); }, 5000);
    };
}

function showAlert(data) {
    if (data.event !== "volunteer_request" || data.id === acceptedId) return;
    alertId = data.id;
    element("alertText").textContent =
        data.severity + " " + data.type + ", about " + data.distanceMeters + " m away";
    element("alertSection").hidden = false;
}

async function setOnline(value) {
    await callApi("PATCH", "/api/volunteers/availability?available=" + value);
    online = value;
    element("onlineButton").textContent = value ? "Go offline" : "Go online";
    showMessage(value ? "You are online. Keep this page open." : "You are offline.");

    if (value) {
        connect();
        sendLocation();
        locationTimer = setInterval(sendLocation, 30000);
    } else {
        clearInterval(locationTimer);
        socket.close();
        element("alertSection").hidden = true;
    }
}

async function accept() {
    const result = await callApi("POST", "/api/accidents/" + alertId + "/volunteer/accept");
    acceptedId = alertId;
    element("alertSection").hidden = true;
    element("caseSection").hidden = false;
    element("directions").href = "https://www.google.com/maps/dir/?api=1&destination="
        + result.latitude + "," + result.longitude;

    element("steps").replaceChildren(...result.firstAid.steps.map((step) => {
        const item = document.createElement("li");
        item.textContent = step;
        return item;
    }));
    element("disclaimer").textContent = result.firstAid.disclaimer;
    showMessage("Accepted. Stay safe.");
}

async function arrived() {
    await callApi("PATCH", "/api/accidents/" + acceptedId + "/volunteer/arrived");
    showMessage("Marked as arrived.");
}

element("applyForm").addEventListener("submit", (event) => {
    event.preventDefault(); // stop the page reloading
    attempt(async () => {
        await callApi("POST", "/api/volunteers/apply", {
            qualification: element("qualification").value,
            certificateNo: element("certificateNo").value,
        });
        showMessage("Application sent. Wait for admin approval.");
    });
});

element("onlineButton").addEventListener("click", () => attempt(() => setOnline(!online)));
element("acceptButton").addEventListener("click", () => attempt(accept));
element("arrivedButton").addEventListener("click", () => attempt(arrived));
element("logoutButton").addEventListener("click", () => Auth.logout());

if (Auth.getUser()) checkApproval();