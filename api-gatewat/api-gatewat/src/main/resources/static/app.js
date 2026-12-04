/*
 * Frontend del laboratorio de microservicios.
 *
 * Todo se consume desde el mismo origen (http://localhost:8080), por lo que
 * las rutas son relativas:
 *   POST /auth/login            -> gateway -> login-service (8081)
 *   GET  /api/microserviceA/**  -> gateway valida JWT -> microserviceA (8082)
 */
(() => {
    "use strict";

    const AUTH_KEY = "microservices-demo.auth";

    const els = {
        loginForm: document.getElementById("login-form"),
        loginButton: document.getElementById("login-button"),
        username: document.getElementById("username"),
        password: document.getElementById("password"),
        loginMessage: document.getElementById("login-message"),

        tokenEmpty: document.getElementById("token-empty"),
        tokenContent: document.getElementById("token-content"),
        chipUser: document.getElementById("chip-user"),
        chipRole: document.getElementById("chip-role"),
        chipExp: document.getElementById("chip-exp"),
        tokenString: document.getElementById("token-string"),
        tokenPayload: document.getElementById("token-payload"),
        copyToken: document.getElementById("copy-token"),
        logout: document.getElementById("logout"),

        callWithToken: document.getElementById("call-with-token"),
        callInfo: document.getElementById("call-info"),
        callWithoutToken: document.getElementById("call-without-token"),

        response: document.getElementById("response"),
        responseStatus: document.getElementById("response-status"),
        responseRequest: document.getElementById("response-request"),
        responseTime: document.getElementById("response-time"),
        responseBody: document.getElementById("response-body"),
    };

    let session = null;

    document.addEventListener("DOMContentLoaded", init);

    function init() {
        els.loginForm.addEventListener("submit", onLogin);
        els.callWithToken.addEventListener("click", () => callMicroservice("/api/microserviceA", true));
        els.callInfo.addEventListener("click", () => callMicroservice("/api/microserviceA/info", true));
        els.callWithoutToken.addEventListener("click", () => callMicroservice("/api/microserviceA", false));
        els.copyToken.addEventListener("click", copyToken);
        els.logout.addEventListener("click", logout);

        session = readSession();
        renderSession();

        // Mantiene actualizado el contador de expiración.
        window.setInterval(renderSession, 30_000);
    }

    /* ------------------------------------------------------------------ */
    /* Login                                                               */
    /* ------------------------------------------------------------------ */
    async function onLogin(event) {
        event.preventDefault();
        hideLoginMessage();
        els.loginButton.disabled = true;

        const username = els.username.value.trim();
        const password = els.password.value;

        try {
            const response = await fetch("/auth/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json",
                },
                body: JSON.stringify({ username, password }),
            });

            const data = parseJson(await response.text());

            if (!response.ok) {
                const detail = data && (data.message || data.error);
                throw new Error(detail || `Error ${response.status} al iniciar sesión`);
            }

            session = {
                token: data.token,
                username: data.username,
                role: data.role,
                expiresAt: Date.now() + data.expiresIn * 1000,
            };
            sessionStorage.setItem(AUTH_KEY, JSON.stringify(session));
            renderSession();

            showLoginMessage(
                `Sesión iniciada como ${data.username} (${data.role}). ` +
                `El token dura ${Math.round(data.expiresIn / 60)} minutos.`,
                "ok"
            );
        } catch (error) {
            showLoginMessage(networkMessage(error), "error");
        } finally {
            els.loginButton.disabled = false;
        }
    }

    /* ------------------------------------------------------------------ */
    /* Tokens                                                              */
    /* ------------------------------------------------------------------ */
    function readSession() {
        const stored = sessionStorage.getItem(AUTH_KEY);
        if (!stored) return null;

        try {
            const parsed = JSON.parse(stored);
            if (!parsed.token || parsed.expiresAt <= Date.now()) {
                sessionStorage.removeItem(AUTH_KEY);
                return null;
            }
            return parsed;
        } catch {
            sessionStorage.removeItem(AUTH_KEY);
            return null;
        }
    }

    function renderSession() {
        if (session && session.expiresAt <= Date.now()) {
            session = null;
            sessionStorage.removeItem(AUTH_KEY);
        }

        const hasSession = Boolean(session);
        els.tokenEmpty.classList.toggle("hidden", hasSession);
        els.tokenContent.classList.toggle("hidden", !hasSession);

        els.callWithToken.disabled = !hasSession;
        els.callInfo.disabled = !hasSession;

        if (!hasSession) {
            els.chipUser.textContent = "—";
            els.chipRole.textContent = "—";
            els.chipExp.textContent = "—";
            els.tokenString.textContent = "";
            els.tokenPayload.textContent = "";
            return;
        }

        const payload = decodeJwt(session.token);
        const minutesLeft = Math.max(0, Math.round((session.expiresAt - Date.now()) / 60_000));

        els.chipUser.textContent = `👤 ${session.username}`;
        els.chipRole.textContent = `rol: ${session.role}`;
        els.chipExp.textContent = minutesLeft > 0
            ? `expira en ${minutesLeft} min`
            : "expirado";

        els.tokenString.textContent = session.token;
        els.tokenPayload.textContent = JSON.stringify(enrichClaims(payload), null, 2);
    }

    function decodeJwt(token) {
        try {
            const part = token.split(".")[1];
            if (!part) return {};

            const base64 = part.replace(/-/g, "+").replace(/_/g, "/");
            const padded = base64 + "=".repeat((4 - (base64.length % 4)) % 4);
            const binary = atob(padded);
            const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0));

            return JSON.parse(new TextDecoder().decode(bytes));
        } catch {
            return {};
        }
    }

    function enrichClaims(claims) {
        const copy = { ...claims };
        for (const field of ["iat", "exp"]) {
            if (typeof copy[field] === "number") {
                copy[field] = new Date(copy[field] * 1000).toLocaleString("es");
            }
        }
        return copy;
    }

    async function copyToken() {
        if (!session) return;

        try {
            await navigator.clipboard.writeText(session.token);
            showLoginMessage("Token copiado al portapapeles.", "ok");
        } catch {
            // Fallback para navegadores/navegación sin permiso de portapapeles.
            const area = document.createElement("textarea");
            area.value = session.token;
            area.style.position = "fixed";
            area.style.opacity = "0";
            document.body.appendChild(area);
            area.select();
            document.execCommand("copy");
            document.body.removeChild(area);
            showLoginMessage("Token copiado al portapapeles.", "ok");
        }
    }

    function logout() {
        session = null;
        sessionStorage.removeItem(AUTH_KEY);
        renderSession();
        els.response.classList.add("hidden");
        showLoginMessage("Sesión cerrada. El token se eliminó del navegador.", "ok");
    }

    /* ------------------------------------------------------------------ */
    /* Llamadas al gateway                                                 */
    /* ------------------------------------------------------------------ */
    async function callMicroservice(path, withToken) {
        if (withToken && !session) {
            showLoginMessage("Primero inicia sesión para obtener un token.", "error");
            return;
        }

        // No pedimos application/json: /api/microserviceA responde texto plano
        // ("MICROSERVICIO A") y /info responde JSON. Con */* aceptamos ambos.
        const headers = { "Accept": "*/*" };
        if (withToken) {
            headers["Authorization"] = `Bearer ${session.token}`;
        }

        els.response.classList.remove("hidden");
        els.responseStatus.textContent = "…";
        els.responseStatus.className = "status warn";
        els.responseRequest.textContent = `GET ${path} · ${withToken ? "con token" : "SIN token"}`;
        els.responseTime.textContent = "";
        els.responseBody.textContent = "Enviando petición…";

        const startedAt = performance.now();

        try {
            const response = await fetch(path, { headers });
            const elapsed = Math.round(performance.now() - startedAt);
            const rawBody = await response.text();

            els.responseStatus.textContent = `${response.status} ${response.statusText || ""}`.trim();
            els.responseStatus.className = "status " + statusClass(response.status);
            els.responseTime.textContent = `${elapsed} ms`;
            els.responseBody.textContent = prettyBody(rawBody);

            // Si un token válido fue rechazado, probablemente expiró.
            if (withToken && response.status === 401) {
                logout();
                showLoginMessage("El gateway rechazó el token. Inicia sesión de nuevo.", "error");
            }
        } catch (error) {
            els.responseStatus.textContent = "ERROR DE RED";
            els.responseStatus.className = "status error";
            els.responseBody.textContent = networkMessage(error);
        }
    }

    function statusClass(status) {
        if (status >= 200 && status < 300) return "ok";
        if (status === 401 || status === 403) return "error";
        return "warn";
    }

    /* ------------------------------------------------------------------ */
    /* Utilidades                                                          */
    /* ------------------------------------------------------------------ */
    function parseJson(text) {
        try {
            return JSON.parse(text);
        } catch {
            return null;
        }
    }

    function prettyBody(raw) {
        const parsed = parseJson(raw);
        return parsed ? JSON.stringify(parsed, null, 2) : raw;
    }

    function networkMessage(error) {
        if (error instanceof TypeError) {
            return "No se pudo conectar con el gateway. " +
                "Comprueba que api-gateway (8080), login (8081) y microserviceA (8082) estén arrancados.";
        }
        return error.message || "Error inesperado";
    }

    function showLoginMessage(text, type) {
        els.loginMessage.textContent = text;
        els.loginMessage.className = `message ${type}`;
    }

    function hideLoginMessage() {
        els.loginMessage.className = "message hidden";
        els.loginMessage.textContent = "";
    }
})();
