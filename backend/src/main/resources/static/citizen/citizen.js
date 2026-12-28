"use strict";
const byId = id => document.getElementById(id);
const form = byId("form");
const dialog = byId("warning");
const feedback = message => { byId("feedback").textContent = message; };
const label = value => value.toLowerCase().replaceAll("_", " ");
let page, pin, savedId, pending, previewUrl;

const session = Auth.getUser();
if (session) {
    byId("session").textContent = "Log out";
    byId("session").onclick = event => {
        event.preventDefault();
        Auth.logout();
    };
}
// Clear private content if the active account changes in a different tab.
window.addEventListener("storage", () => {
    if (session?.userId !== Auth.getUser()?.userId) location.reload();
});

function element(tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    return node;
}

// Duplicate warnings need the full 409 response. Photos use multipart data or binary responses.
async function api(path, body, photo = false) {
    const headers = {};
    const token = Auth.getToken();
    if (token && path !== "/active") headers.Authorization = "Bearer " + token;
    if (typeof body === "string") headers["Content-Type"] = "application/json";
    const response = await fetch("/api/accidents" + path, {
        method: body === undefined ? "GET" : "POST", body, headers
    });
    if (photo && response.ok) return response.blob();
    const data = await response.json().catch(() => ({}));
    if (response.status === 409 && data.accidentId) return data;
    if (response.status === 401) {
        Auth.logout();
        throw Error("Please log in again.");
    }
    if (!response.ok) throw Error(data.message || "Request failed (" + response.status + ")");
    return data;
}

async function run(button, action) {
    button.disabled = true;
    feedback("");
    try { await action(); }
    catch (error) { feedback(error.message); byId("feedback").scrollIntoView({block:"center"}); }
    finally { button.disabled = false; }
}

const map = window.L && L.map("canvas").setView([7.21,79.84], 12);
const markers = map && L.layerGroup().addTo(map);
if (map) {
    L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom:19, attribution:'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(map);
    map.on("click", event => {
        if (page === "report" && !savedId) setPoint(event.latlng.lat, event.latlng.lng);
    });
} else {
    byId("canvas").textContent = "Map unavailable. Use GPS or enter coordinates below.";
}

function setPoint(lat, lng) {
    form.elements.latitude.value = lat.toFixed(6);
    form.elements.longitude.value = lng.toFixed(6);
    if (!map) return;
    pin?.remove();
    pin = L.circleMarker([lat,lng], {color:"#005b52", fillOpacity:0.8}).addTo(map);
    map.setView([lat,lng], Math.max(map.getZoom(),15));
}
byId("gps").onclick = () => {
    if (!navigator.geolocation) return feedback("Use HTTPS or localhost for GPS, or pick a point on the map.");
    navigator.geolocation.getCurrentPosition(position => {
        if (page === "report" && !savedId) setPoint(position.coords.latitude,position.coords.longitude);
    }, () => feedback("GPS unavailable. Tap the map or enter coordinates."), {timeout:10000});
};

function actionButton(text, action) {
    const button = element("button",text);
    button.onclick = () => run(button, () => action(button));
    return button;
}
async function confirmAccident(id) {
    if (!Auth.requireRole("CITIZEN")) return;
    const result = await callApi("POST", "/api/accidents/" + id + "/confirm");
    feedback("Confirmed report #" + id + " · " + result.confirmationCount + " witnesses");
    if (page === "map") await loadMap();
}

let fitted = false;
let revision = 0;
async function loadMap() {
    const request = ++revision;
    const reports = await api("/active");
    if (page !== "map" || request !== revision) return;
    const list = byId("list");
    list.replaceChildren();
    markers?.clearLayers();
    byId("count").textContent = "Active reports (" + reports.length + ")";
    byId("updated").textContent = "Updated " + new Date().toLocaleTimeString();
    if (!reports.length) list.append(element("p","No active accidents reported."));
    const points = [];
    for (const report of reports) {
        const point = [report.latitude,report.longitude];
        const responding = report.needs.some(need => need.status !== "WAITING");
        const title = "#" + report.id + " · " + label(report.type);
        const card = element("article","");
        card.append(element("h3",title),element("p",label(report.severity) + " · " + label(report.status)
            + " · Confirmations " + report.confirmationCount + " · Volunteers " + report.volunteersResponding));
        for (const need of report.needs) card.append(element("div",label(need.serviceType) + " · " + label(need.status)));
        if (map) {
            points.push(point);
            const marker = L.circleMarker(point,{radius:9,color:"white",weight:3,fillOpacity:1,
                fillColor:responding ? "#dd7100" : "#c12638"}).bindPopup(element("b",title)).addTo(markers);
            card.append(actionButton("Locate", () => {
                map.setView(point,16);
                marker.openPopup();
                byId("canvas").scrollIntoView({block:"center"});
            }));
        } else card.append(element("p",point.join(", ")));
        card.append(actionButton("I also see this", () => confirmAccident(report.id)));
        list.append(card);
    }
    if (!fitted && points.length) {
        map.fitBounds(points,{padding:[30,30],maxZoom:15});
        fitted = true;
    }
}
byId("refresh").onclick = event => run(event.currentTarget,loadMap);

async function loadHistory() {
    const history = byId("history");
    history.replaceChildren();
    const reports = await callApi("GET", "/api/accidents/mine");
    if (page !== "mine") return;
    if (!reports.length) history.append(element("p","You have no reports yet."));
    for (const report of reports) {
        const card = element("article","");
        card.append(element("h3","#" + report.id + " · " + label(report.type) + " · " + label(report.status)),
            element("p",label(report.severity) + " · " + new Date(report.createdAt + "Z").toLocaleString()));
        card.append(actionButton("View photo", async button => {
            const blob = await api("/" + report.id + "/photo", undefined, true);
            const image = element("img","");
            image.alt = "Private report photo";
            image.onload = image.onerror = () => URL.revokeObjectURL(image.src);
            image.src = URL.createObjectURL(blob);
            button.replaceWith(image);
        }));
        history.append(card);
    }
}

byId("photo").onchange = () => {
    const input = byId("photo");
    const file = input.files[0];
    URL.revokeObjectURL(previewUrl);
    byId("preview").hidden = true;
    if (!file) return;
    if (!["image/jpeg","image/png"].includes(file.type) || file.size > 5*1024*1024) {
        input.value = "";
        return feedback("Choose a JPEG or PNG up to 5 MB.");
    }
    previewUrl = URL.createObjectURL(file);
    byId("preview").src = previewUrl;
    byId("preview").hidden = false;
};

async function uploadPhoto(id, file) {
    const data = new FormData();
    data.append("photo",file);
    byId("photoState").textContent = "Uploading photo…";
    byId("retry").hidden = true;
    try {
        await api("/" + id + "/photo",data);
        if (id === savedId) byId("photoState").textContent = "Photo saved privately.";
    } catch (error) {
        if (id !== savedId) return;
        byId("photoState").textContent = "Report saved. Photo failed. " + error.message;
        byId("retry").hidden = false;
        byId("retry").onclick = () => uploadPhoto(id,file);
    }
}

async function submitReport(json, file, anyway = false) {
    const result = await api(anyway ? "?reportAnyway=true" : "",json);
    if (result.accidentId) {
        pending = {json,file,id:result.accidentId};
        byId("match").textContent = "#" + result.accidentId + " · " + label(result.type)
            + " · " + result.distanceMeters + " m away, reported in the last 10 minutes."
            + (result.canConfirm ? "" : " You already count as a witness.");
        byId("confirm").hidden = !result.canConfirm;
        dialog.showModal();
        return;
    }
    savedId = result.id;
    form.hidden = true;
    byId("receipt").hidden = false;
    byId("saved").textContent = "Report #" + savedId + " saved";
    byId("services").textContent = result.servicesAlerted
        ? "Demo alerts requested · " + Object.entries(result.servicesAlerted).map(([key,n])=>label(key)+" "+n).join(", ")
        : "No dispatch confirmation available.";
    const guide = byId("guide");
    guide.replaceChildren();
    if (result.firstAid?.steps?.length) {
        showFirstAid(guide, result.firstAid);
    }
    byId("saved").scrollIntoView({block:"center"});
    if (file) await uploadPhoto(savedId,file);
}

form.onsubmit = event => {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(form));
    body.latitude = Number(body.latitude);
    body.longitude = Number(body.longitude);
    body.injured = body.injured === "true";
    run(form.querySelector("[type=submit]"), () => submitReport(JSON.stringify(body),byId("photo").files[0]));
};
byId("cancel").onclick = () => dialog.close();
byId("separate").onclick = () => {
    dialog.close();
    run(form.querySelector("[type=submit]"), () => submitReport(pending.json,pending.file,true));
};
byId("confirm").onclick = () => {
    dialog.close();
    run(form.querySelector("[type=submit]"),async () => {
        await confirmAccident(pending.id);
        form.reset();
        byId("photo").onchange();
        pin?.remove();
        location.hash = "map";
    });
};

function showPage() {
    page = ["mine","report"].includes(location.hash.slice(1)) ? location.hash.slice(1) : "map";
    if (page !== "map" && !Auth.requireRole("CITIZEN")) return;
    feedback("");
    byId("title").textContent = {map:"Active accidents",mine:"My reports",report:"Report an accident"}[page];
    for (const link of document.querySelectorAll("nav a")) {
        if (link.hash === "#" + page) link.setAttribute("aria-current","page");
        else link.removeAttribute("aria-current");
    }
    byId("start").hidden = page === "report";
    byId("locations").hidden = page === "mine";
    byId("publicPanel").hidden = page !== "map";
    byId("minePanel").hidden = page !== "mine";
    byId("reportPanel").hidden = page !== "report";
    map?.invalidateSize();
    if (savedId && page !== "report") {
        window.speechSynthesis?.cancel();
        savedId = null;
        form.reset();
        byId("photo").onchange();
        byId("photoState").textContent = "";
        byId("retry").hidden = true;
        byId("receipt").hidden = true;
        form.hidden = false;
        pin?.remove();
    }
    if (page === "mine") loadHistory().catch(error => feedback(error.message));
    if (page === "map") {
        pin?.remove();
        loadMap().catch(error => feedback(error.message));
    }
    if (page === "report") {
        markers?.clearLayers();
        if (pin && map && form.elements.latitude.value) pin.addTo(map);
    }
}
window.addEventListener("hashchange",showPage);
showPage();

// Coalesce bursts of status changes and refresh the privacy-filtered public list.
let scheduled = false;
function refreshSoon() {
    if (page !== "map" || scheduled || document.hidden) return;
    scheduled = true;
    setTimeout(() => {
        scheduled = false;
        if (page === "map") loadMap().catch(error => feedback(error.message));
    },1000);
}
function connectPublicMap() {
    const protocol = location.protocol === "https:" ? "wss://" : "ws://";
    const socket = new WebSocket(protocol + location.host + "/ws/public");
    socket.onopen = refreshSoon;
    socket.onmessage = refreshSoon;
    socket.onclose = () => setTimeout(connectPublicMap, 5000);
}
connectPublicMap();
document.addEventListener("visibilitychange", refreshSoon);
setInterval(refreshSoon, 30000);
