(() => {
    const adminPaths = ["/upload.html", "/allocate.html", "/invigilation.html", "/reports.html"];
    const allowedNextPaths = [...adminPaths, "/"];
    const csvTypes = ["students", "halls", "invigilators", "exams"];
    const backupPrefix = "examease.csv.";
    const restoreFlag = "examease.restore-needed";

    async function request(url, options = {}) {
        const response = await fetch(url, {
            credentials: "same-origin",
            ...options
        });
        const contentType = response.headers.get("content-type") || "";
        const body = contentType.includes("application/json")
            ? await response.json()
            : await response.text();

        if (!response.ok) {
            throw new Error(body && typeof body === "object" && body.message
                ? body.message
                : "The request could not be completed.");
        }
        return body;
    }

    function showMessage(element, message, kind = "") {
        if (!element) {
            return;
        }
        element.textContent = message;
        element.className = `message ${kind}`.trim();
    }

    function initializeMobileNavigation() {
        const toggle = document.querySelector("#nav-toggle");
        const navigation = document.querySelector("#main-navigation");
        if (!toggle || !navigation) {
            return;
        }

        toggle.addEventListener("click", () => {
            const expanded = toggle.getAttribute("aria-expanded") !== "true";
            toggle.setAttribute("aria-expanded", String(expanded));
            toggle.setAttribute("aria-label", expanded ? "Close navigation" : "Open navigation");
            navigation.classList.toggle("is-open", expanded);
        });

        navigation.querySelectorAll("a").forEach(link => {
            link.addEventListener("click", () => {
                toggle.setAttribute("aria-expanded", "false");
                toggle.setAttribute("aria-label", "Open navigation");
                navigation.classList.remove("is-open");
            });
        });
    }

    function initializeTabCursor() {
        const navigation = document.querySelector("#main-navigation");
        if (!navigation) {
            return;
        }

        const links = Array.from(navigation.querySelectorAll("a"));
        if (links.length === 0) {
            return;
        }

        const cursor = document.createElement("span");
        cursor.className = "nav-cursor";
        cursor.setAttribute("aria-hidden", "true");
        navigation.prepend(cursor);

        let activeLink = navigation.querySelector('a[aria-current="page"]') || links[0];
        let firstPosition = true;

        function moveCursor(link, animate = true) {
            const mobile = window.matchMedia("(max-width: 760px)").matches;
            if (!link || (mobile && !navigation.classList.contains("is-open"))) {
                cursor.classList.remove("is-visible");
                return;
            }

            const navigationRect = navigation.getBoundingClientRect();
            const linkRect = link.getBoundingClientRect();
            cursor.style.width = `${linkRect.width}px`;
            cursor.style.height = `${linkRect.height}px`;
            cursor.style.transform = `translate(${linkRect.left - navigationRect.left}px, ${linkRect.top - navigationRect.top}px)`;
            cursor.classList.toggle("is-instant", !animate || firstPosition);
            cursor.classList.add("is-visible");
            if (firstPosition) {
                requestAnimationFrame(() => cursor.classList.remove("is-instant"));
                firstPosition = false;
            }
        }

        links.forEach(link => {
            link.addEventListener("mouseenter", () => moveCursor(link));
            link.addEventListener("focus", () => moveCursor(link));
            link.addEventListener("click", () => {
                activeLink = link;
                moveCursor(link);
            });
        });

        navigation.addEventListener("mouseleave", () => moveCursor(activeLink));
        navigation.addEventListener("focusout", event => {
            if (!navigation.contains(event.relatedTarget)) {
                moveCursor(activeLink);
            }
        });
        const toggle = document.querySelector("#nav-toggle");
        if (toggle) {
            toggle.addEventListener("click", () => {
                if (toggle.getAttribute("aria-expanded") === "true") {
                    requestAnimationFrame(() => moveCursor(activeLink, false));
                } else {
                    cursor.classList.remove("is-visible");
                }
            });
        }
        window.addEventListener("resize", () => moveCursor(activeLink, false));

        requestAnimationFrame(() => moveCursor(activeLink));
    }

    function makeElement(tagName, text, className = "") {
        const element = document.createElement(tagName);
        if (text !== undefined && text !== null) {
            element.textContent = String(text);
        }
        if (className) {
            element.className = className;
        }
        return element;
    }

    function sessionStore() {
        try {
            return window.sessionStorage;
        } catch (error) {
            if (error instanceof DOMException && error.name === "SecurityError") {
                return null;
            }
            throw error;
        }
    }

    function readCsvBackups(storage) {
        return csvTypes
            .map(type => ({ type, csv: storage.getItem(`${backupPrefix}${type}`) }))
            .filter(backup => backup.csv !== null);
    }

    function showRestoreMessage(message, kind) {
        const messageElement = document.querySelector(".message");
        if (messageElement) {
            showMessage(messageElement, message, kind);
        }
    }

    async function restoreSessionBackups(authenticated) {
        const storage = sessionStore();
        if (!storage) {
            return;
        }

        const backups = readCsvBackups(storage);
        if (backups.length === 0) {
            return;
        }

        const counts = await request("/api/public/dashboard");
        const serverIsEmpty = Object.values(counts).every(count => count === 0);
        const restorationRequired = storage.getItem(restoreFlag) === "true" || serverIsEmpty;
        if (!restorationRequired) {
            return;
        }

        storage.setItem(restoreFlag, "true");
        if (!authenticated) {
            showRestoreMessage(
                "Render cleared its temporary data. Sign in to restore CSV backups from this browser tab.",
                "warning");
            return;
        }

        showRestoreMessage("Restoring CSV backups from this browser tab…", "warning");
        const restoredCounts = {};
        for (const backup of backups) {
            const formData = new FormData();
            formData.append(
                "file",
                new Blob([backup.csv], { type: "text/csv" }),
                `${backup.type}.csv`);
            const result = await request(`/api/admin/upload/${backup.type}`, {
                method: "POST",
                body: formData
            });
            restoredCounts[backup.type] = result.count;
        }

        const currentCounts = await request("/api/public/dashboard");
        for (const [type, count] of Object.entries(restoredCounts)) {
            if (currentCounts[type] !== count) {
                throw new Error(`The restored ${type} count did not match the uploaded CSV.`);
            }
        }
        storage.removeItem(restoreFlag);
        showRestoreMessage(
            "CSV data was restored from this browser tab's session backup.",
            "success");
    }

    async function initializeNavigation() {
        const statusElement = document.querySelector("#auth-status");
        const loginLink = document.querySelector("#login-link");
        const logoutButton = document.querySelector("#logout-button");
        let authenticated = false;

        try {
            const status = await request("/api/auth/status");
            authenticated = status.authenticated;
            if (statusElement) {
                statusElement.textContent = authenticated ? "Admin signed in" : "Guest";
            }
        } catch (error) {
            if (statusElement) {
                statusElement.textContent = "Server unavailable";
            }
        }

        if (loginLink) {
            loginLink.hidden = authenticated;
        }
        if (logoutButton) {
            logoutButton.hidden = !authenticated;
            logoutButton.addEventListener("click", async () => {
                try {
                    await request("/api/auth/logout", { method: "POST" });
                    window.location.href = "/";
                } catch (error) {
                    if (statusElement) {
                        statusElement.textContent = error.message;
                    }
                }
            });
        }

        if (document.body.dataset.adminPage === "true" && !authenticated) {
            const returnPath = window.location.pathname + window.location.search;
            window.location.replace(`/login.html?next=${encodeURIComponent(returnPath)}`);
        }
        try {
            await restoreSessionBackups(authenticated);
        } catch (error) {
            showRestoreMessage(`Could not restore the browser-session CSV backup: ${error.message}`, "error");
        }
        return authenticated;
    }

    initializeMobileNavigation();
    initializeTabCursor();
    const ready = initializeNavigation();
    window.examEase = Object.freeze({
        request,
        showMessage,
        makeElement,
        saveCsvBackup(type, csv) {
            const storage = sessionStore();
            if (!storage || !csvTypes.includes(type)) {
                return false;
            }
            try {
                storage.setItem(`${backupPrefix}${type}`, csv);
                return true;
            } catch (error) {
                if (error instanceof DOMException
                        && (error.name === "QuotaExceededError" || error.name === "SecurityError")) {
                    return false;
                }
                throw error;
            }
        },
        hasAllCsvBackups() {
            const storage = sessionStore();
            return storage !== null
                && csvTypes.every(type => storage.getItem(`${backupPrefix}${type}`) !== null);
        },
        ready,
        isAllowedNext(path) {
            return allowedNextPaths.includes(path);
        }
    });
})();
