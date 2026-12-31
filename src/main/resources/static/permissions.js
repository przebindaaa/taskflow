"use strict";

// ========================================
// TASKFLOW - UPRAWNIENIA INTERFEJSU
// ========================================

window.TaskFlowPermissions = {
    loaded: false,
    userId: null,
    fullName: "",
    admin: false,
    canManageUsers: false,
    projects: []
};

// ========================================
// POBIERANIE UPRAWNIEŃ
// ========================================

async function loadCurrentPermissions() {

    const response = await fetch(
        "/api/me/permissions",
        {
            credentials: "same-origin",
            cache: "no-store"
        }
    );

    if (!response.ok) {
        throw new Error(
            "Nie udało się pobrać uprawnień użytkownika."
        );
    }

    const data = await response.json();

    window.TaskFlowPermissions = {
        loaded: true,
        userId: data.userId,
        fullName: data.fullName || "",
        admin: data.admin === true,
        canManageUsers: data.canManageUsers === true,
        projects: Array.isArray(data.projects)
            ? data.projects
            : []
    };

    displayCurrentUser();
    updateAdminInterface();

    document.dispatchEvent(
        new CustomEvent("taskflow:permissions-ready", {
            detail: window.TaskFlowPermissions
        })
    );

    return window.TaskFlowPermissions;
}

// ========================================
// SPRAWDZANIE UPRAWNIEŃ
// ========================================

function canManageTaskFlowUsers() {

    return window.TaskFlowPermissions.loaded
        && window.TaskFlowPermissions.canManageUsers;
}

function getProjectPermission(projectId) {

    if (!window.TaskFlowPermissions.loaded) {
        return null;
    }

    return window.TaskFlowPermissions.projects.find(
        project => String(project.projectId) ===
            String(projectId)
    ) || null;
}

function canEditTaskFlowProject(projectId) {

    const permission = getProjectPermission(projectId);

    return permission !== null
        && permission.canEditProject === true;
}

function canManageTaskFlowMembers(projectId) {

    const permission = getProjectPermission(projectId);

    return permission !== null
        && permission.canManageMembers === true;
}

// ========================================
// INFORMACJA O ZALOGOWANYM UŻYTKOWNIKU
// ========================================

function displayCurrentUser() {

    const nameElement =
        document.getElementById("currentUserName");

    const roleElement =
        document.getElementById("currentUserRole");

    const permissions = window.TaskFlowPermissions;

    if (nameElement) {
        nameElement.textContent =
            permissions.fullName || "Użytkownik";
    }

    if (roleElement) {
        roleElement.textContent = permissions.admin
            ? "Administrator aplikacji"
            : "Użytkownik TaskFlow";
    }
}

// ========================================
// PRZYCISK ADMINISTRACYJNY
// ========================================

function updateAdminInterface() {

    const addUserButton =
        document.getElementById("addUserBtn");

    if (addUserButton) {
        addUserButton.hidden = !canManageTaskFlowUsers();
    }
}

// ========================================
// URUCHOMIENIE
// ========================================

// Pozostałe moduły mogą zaczekać
// na to Promise przed wyświetleniem
// przycisków zależnych od uprawnień.

window.taskFlowPermissionsReady =
    loadCurrentPermissions().catch(error => {

        console.error(
            "Błąd uprawnień TaskFlow:",
            error
        );

        // W razie błędu nie przyznajemy
        // żadnych dodatkowych uprawnień.
        window.TaskFlowPermissions = {
            loaded: false,
            userId: null,
            fullName: "",
            admin: false,
            canManageUsers: false,
            projects: []
        };

        updateAdminInterface();

        const roleElement =
            document.getElementById("currentUserRole");

        if (roleElement) {
            roleElement.textContent =
                "Nie udało się pobrać uprawnień";
        }

        return window.TaskFlowPermissions;
    });
