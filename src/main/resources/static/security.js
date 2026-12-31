
// ========================================
// TASKFLOW - OCHRONA ŻĄDAŃ CSRF
// ========================================

// Zachowujemy oryginalną funkcję fetch.
const taskflowOriginalFetch = window.fetch.bind(window);

// Token przechowywany tylko w pamięci strony.
let taskflowCsrfToken = null;
let taskflowCsrfPromise = null;

// ========================================
// POBIERANIE TOKENU Z SERWERA
// ========================================

async function taskflowGetCsrfToken() {

    if (taskflowCsrfToken) {
        return taskflowCsrfToken;
    }

    if (!taskflowCsrfPromise) {

        taskflowCsrfPromise = (async () => {

            const response = await taskflowOriginalFetch(
                "/api/csrf",
                {
                    method: "GET",
                    credentials: "same-origin",
                    cache: "no-store"
                }
            );

            if (!response.ok) {
                throw new Error(
                    "Nie udało się uzyskać tokenu CSRF."
                );
            }

            const data = await response.json();

            if (!data.token) {
                throw new Error(
                    "Serwer nie zwrócił tokenu CSRF."
                );
            }

            taskflowCsrfToken = data.token;

            return taskflowCsrfToken;

        })().catch(error => {

            // Pozwalamy spróbować ponownie,
            // jeśli serwer chwilowo nie odpowiada.
            taskflowCsrfPromise = null;

            throw error;
        });
    }

    return taskflowCsrfPromise;
}

// ========================================
// AUTOMATYCZNE DODAWANIE TOKENU
// ========================================

window.fetch = async function(input, options = {}) {

    const requestUrl = typeof input === "string"
        ? input
        : input.url;

    const url = new URL(
        requestUrl,
        window.location.href
    );

    const method = (
        options.method ||
        (input instanceof Request ? input.method : "GET")
    ).toUpperCase();

    const changesData = ![
        "GET",
        "HEAD",
        "OPTIONS",
        "TRACE"
    ].includes(method);

    // Chronimy tylko żądania do naszej aplikacji.
    if (
        changesData &&
        url.origin === window.location.origin
    ) {

        const token = await taskflowGetCsrfToken();

        const headers = new Headers(
            options.headers ||
            (input instanceof Request
                ? input.headers
                : undefined)
        );

        headers.set("X-CSRF-TOKEN", token);

        return taskflowOriginalFetch(input, {
            ...options,
            method,
            headers,
            credentials: "same-origin"
        });
    }

    return taskflowOriginalFetch(input, options);
};
