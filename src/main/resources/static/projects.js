
const PROJECTS_API_URL = "/api/projects";

// ========================================
// ELEMENTY STRONY
// ========================================

const addProjectBtn =
    document.getElementById("addProjectBtn");

const projectDialog =
    document.getElementById("projectDialog");

const projectForm =
    document.getElementById("projectForm");

const cancelProjectBtn =
    document.getElementById("cancelProjectBtn");

const submitProjectBtn =
    document.getElementById("submitProjectBtn");

const projectDialogTitle =
    document.getElementById("projectDialogTitle");

const projectsContainer =
    document.getElementById("projectsContainer");

const projectNameInput =
    document.getElementById("projectName");

const projectDescriptionInput =
    document.getElementById("projectDescription");

let editingProjectId = null;

// ========================================
// AKTUALIZACJA FILTRA KANBAN
// ========================================

function updateProjectFilter(projects) {

    const filter =
        document.getElementById("projectFilter");

    if (!filter) {
        console.error("Brak filtra projectFilter");
        return;
    }

    const previousValue = filter.value || "all";

    filter.replaceChildren();

    const allOption = document.createElement("option");
    allOption.value = "all";
    allOption.textContent = "Wszystkie projekty";

    filter.appendChild(allOption);

    // ETAP 55E:
    // Nie dodajemy opcji "Bez projektu".
    // Backend udostepnia zadania tylko
    // z projektow zalogowanego uzytkownika.

    projects.forEach(project => {

        const option = document.createElement("option");

        option.value = String(project.id);
        option.textContent = project.name;

        filter.appendChild(option);
    });

    const exists = Array.from(filter.options)
        .some(option => option.value === previousValue);

    filter.value = exists ? previousValue : "all";

    filter.dispatchEvent(new Event("change"));
}

// ========================================
// POBIERANIE PROJEKTÓW
// ========================================

async function loadProjects() {

    const response = await fetch(PROJECTS_API_URL);

    if (!response.ok) {
        throw new Error(
            "Nie udało się pobrać projektów."
        );
    }

    const projects = await response.json();

    displayProjects(projects);
    updateProjectFilter(projects);

    return projects;
}

// ========================================
// OTWIERANIE TABLICY PROJEKTU
// ========================================

async function openProjectTasks(project) {

    const filter =
        document.getElementById("projectFilter");

    if (!filter) {
        alert("Nie znaleziono filtra projektów.");
        return;
    }

    const projectId = String(project.id);

    let exists = Array.from(filter.options)
        .some(option => option.value === projectId);

    if (!exists) {

        try {
            await loadProjects();
        } catch (error) {
            console.error(error);
            alert("Nie udało się odświeżyć projektów.");
            return;
        }

        exists = Array.from(filter.options)
            .some(option => option.value === projectId);
    }

    if (!exists) {
        alert("Ten projekt nie jest już dostępny.");
        return;
    }

    filter.value = projectId;

    filter.dispatchEvent(new Event("change"));

    const tasksSection =
        document.getElementById("tasks");

    if (tasksSection) {
        tasksSection.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    }
}

// ========================================
// PODGLĄD ZESPOŁU DLA MEMBER
// ========================================

async function openReadonlyMembersDialog(project) {

    const dialog = document.createElement("dialog");

    dialog.className = "members-dialog";

    dialog.style.width = "min(540px, 94vw)";
    dialog.style.maxHeight = "85vh";
    dialog.style.overflowY = "auto";

    const heading = document.createElement("h2");
    heading.textContent = "Podgląd zespołu";

    const subtitle = document.createElement("p");
    subtitle.textContent = "Projekt: " + project.name;

    const information = document.createElement("p");
    information.textContent =
        "Masz dostęp do listy członków, " +
        "ale nie możesz zarządzać tym zespołem.";

    const content = document.createElement("div");
    content.textContent = "Ładowanie członków...";

    const closeButton = document.createElement("button");
    closeButton.type = "button";
    closeButton.textContent = "Zamknij";
    closeButton.style.marginTop = "18px";

    closeButton.addEventListener("click", () => {
        dialog.close();
    });

    dialog.addEventListener("close", () => {
        dialog.remove();
    });

    dialog.appendChild(heading);
    dialog.appendChild(subtitle);
    dialog.appendChild(information);
    dialog.appendChild(content);
    dialog.appendChild(closeButton);

    document.body.appendChild(dialog);

    dialog.showModal();

    try {

        const response = await fetch(
            `${PROJECTS_API_URL}/${project.id}/members`
        );

        if (!response.ok) {
            throw new Error(
                "Nie udało się pobrać członków."
            );
        }

        const members = await response.json();

        if (!Array.isArray(members)) {
            throw new Error(
                "Nieprawidłowa odpowiedź serwera."
            );
        }

        content.replaceChildren();

        if (members.length === 0) {

            content.textContent =
                "Ten projekt nie ma jeszcze członków.";

            return;
        }

        members.forEach(member => {

            const memberRow =
                document.createElement("div");

            memberRow.style.padding = "12px 0";
            memberRow.style.borderBottom =
                "1px solid #e5e7eb";

            const name =
                document.createElement("strong");

            name.textContent =
                member.fullName ||
                member.userFullName ||
                member.user?.fullName ||
                member.name ||
                ("Użytkownik ID " +
                    (member.userId ||
                     member.user?.id ||
                     "—"));

            const role =
                document.createElement("p");

            role.style.margin = "5px 0";

            role.textContent =
                member.role === "OWNER"
                    ? "Kierownik projektu"
                    : "Członek zespołu";

            memberRow.appendChild(name);
            memberRow.appendChild(role);

            content.appendChild(memberRow);
        });

    } catch (error) {

        console.error(error);

        content.textContent =
            "Nie udało się pobrać zespołu.";
    }
}

// ========================================
// TWORZENIE KARTY PROJEKTU
// ========================================

function createProjectCard(project) {

    const card = document.createElement("div");
    card.classList.add("project-card");

    const title = document.createElement("h3");
    title.textContent = project.name;

    card.appendChild(title);

    const description = document.createElement("p");

    description.textContent =
        project.description || "Brak opisu projektu";

    card.appendChild(description);

    // Kliknięcie karty otwiera tablicę.
    card.addEventListener("click", event => {

        if (event.target.closest("button")) {
            return;
        }

        openProjectTasks(project);
    });

    const actions = document.createElement("div");
    actions.classList.add("project-actions");

    // ========================================
    // SPRAWDZENIE UPRAWNIEŃ
    // ========================================

    const canEdit =
        canEditTaskFlowProject(project.id);

    const canManageMembers =
        canManageTaskFlowMembers(project.id);

    // ========================================
    // EDYTUJ - OWNER
    // ========================================

    if (canEdit) {

        const editButton =
            document.createElement("button");

        editButton.type = "button";
        editButton.textContent = "Edytuj";

        editButton.classList.add(
            "edit-project-btn"
        );

        editButton.addEventListener("click", event => {

            event.stopPropagation();

            if (!canEditTaskFlowProject(project.id)) {
                alert("Nie masz uprawnień do edycji.");
                return;
            }

            openEditProjectDialog(project);
        });

        actions.appendChild(editButton);
    }

    // ========================================
    // ZESPÓŁ - OWNER LUB MEMBER
    // ========================================

    const membersButton =
        document.createElement("button");

    membersButton.type = "button";

    membersButton.classList.add(
        "manage-members-btn"
    );

    membersButton.textContent = canManageMembers
        ? "Zarządzaj zespołem"
        : "Podgląd zespołu";

    membersButton.addEventListener("click", event => {

        event.stopPropagation();

        if (canManageTaskFlowMembers(project.id)) {

            if (typeof openMembersDialog === "function") {

                openMembersDialog(project);

            } else {

                alert(
                    "Nie udało się otworzyć zespołu. " +
                    "Sprawdź plik members.js."
                );
            }

        } else {

            openReadonlyMembersDialog(project);
        }
    });

    actions.appendChild(membersButton);

    // ========================================
    // USUŃ - OWNER
    // ========================================

    if (canEdit) {

        const deleteButton =
            document.createElement("button");

        deleteButton.type = "button";
        deleteButton.textContent = "Usuń";

        deleteButton.classList.add(
            "delete-project-btn"
        );

        deleteButton.addEventListener(
            "click",
            async event => {

                event.stopPropagation();

                if (!canEditTaskFlowProject(project.id)) {

                    alert(
                        "Nie masz uprawnień " +
                        "do usunięcia projektu."
                    );

                    return;
                }

                // ETAP 55E:
                // Zgodnie z poprawionym ProjectService
                // czlonkostwo nie blokuje usuniecia
                // projektu bez zadan.

                const confirmed = confirm(
                    "Czy na pewno chcesz usunąć projekt: " +
                    project.name + "?\n\n" +
                    "Projekt zawierający zadania " +
                    "nie może zostać usunięty."
                );

                if (!confirmed) {
                    return;
                }

                deleteButton.disabled = true;

                try {

                    const response = await fetch(
                        `${PROJECTS_API_URL}/${project.id}`,
                        {
                            method: "DELETE"
                        }
                    );

                    if (response.status === 403) {

                        alert(
                            "Nie masz uprawnień " +
                            "do usunięcia projektu."
                        );

                        return;
                    }

                    if (response.status === 409) {

                        alert(
                            "Nie można usunąć projektu \"" +
                            project.name +
                            "\", ponieważ zawiera zadania."
                        );

                        return;
                    }

                    if (response.status === 404) {

                        alert("Ten projekt już nie istnieje.");

                        await loadProjects();
                        return;
                    }

                    if (!response.ok) {

                        throw new Error(
                            "Błąd usuwania projektu."
                        );
                    }

                    await loadProjects();

                } catch (error) {

                    console.error(error);

                    alert(
                        "Nie udało się usunąć projektu."
                    );

                } finally {

                    deleteButton.disabled = false;
                }
            }
        );

        actions.appendChild(deleteButton);
    }

    card.appendChild(actions);

    return card;
}

// ========================================
// WYŚWIETLANIE PROJEKTÓW
// ========================================

function displayProjects(projects) {

    projectsContainer.replaceChildren();

    if (projects.length === 0) {

        const message = document.createElement("p");

        message.textContent =
            "Nie masz jeszcze projektów. " +
            "Utwórz pierwszy!";

        projectsContainer.appendChild(message);

        return;
    }

    projects.forEach(project => {

        projectsContainer.appendChild(
            createProjectCard(project)
        );
    });
}

// ========================================
// TWORZENIE NOWEGO PROJEKTU
// ========================================

addProjectBtn.addEventListener("click", () => {

    editingProjectId = null;

    projectForm.reset();

    projectDialogTitle.textContent = "Nowy projekt";
    submitProjectBtn.textContent = "Utwórz projekt";

    projectDialog.showModal();
});

// ========================================
// EDYCJA PROJEKTU
// ========================================

function openEditProjectDialog(project) {

    if (!canEditTaskFlowProject(project.id)) {

        alert(
            "Nie masz uprawnień do edycji projektu."
        );

        return;
    }

    editingProjectId = project.id;

    projectNameInput.value = project.name;

    projectDescriptionInput.value =
        project.description || "";

    projectDialogTitle.textContent = "Edytuj projekt";
    submitProjectBtn.textContent = "Zapisz zmiany";

    projectDialog.showModal();
}

// ========================================
// ANULOWANIE FORMULARZA
// ========================================

cancelProjectBtn.addEventListener("click", () => {
    projectDialog.close();
});

projectDialog.addEventListener("close", () => {
    editingProjectId = null;
});

// ========================================
// ZAPISYWANIE PROJEKTU
// ========================================

projectForm.addEventListener(
    "submit",
    async event => {

        event.preventDefault();

        const name = projectNameInput.value.trim();

        const description =
            projectDescriptionInput.value.trim();

        if (!name || name.length > 100) {

            alert(
                "Nazwa projektu musi mieć " +
                "od 1 do 100 znaków."
            );

            return;
        }

        const project = {
            name,
            description
        };

        const isEditing = editingProjectId !== null;

        if (
            isEditing &&
            !canEditTaskFlowProject(editingProjectId)
        ) {

            alert(
                "Nie masz uprawnień do edycji projektu."
            );

            return;
        }

        const url = isEditing
            ? `${PROJECTS_API_URL}/${editingProjectId}`
            : PROJECTS_API_URL;

        submitProjectBtn.disabled = true;

        try {

            const response = await fetch(url, {

                method: isEditing ? "PUT" : "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(project)
            });

            if (response.status === 403) {

                alert(
                    "Nie masz uprawnień " +
                    "do zapisania projektu."
                );

                return;
            }

            if (!response.ok) {

                throw new Error(
                    "Nie udało się zapisać projektu."
                );
            }

            projectDialog.close();
            projectForm.reset();

            editingProjectId = null;

            // Nowy projekt ma już właściciela
            // w bazie. Odświeżamy uprawnienia.
            await window.taskFlowPermissionsReady;

            if (!isEditing) {

                await loadCurrentPermissions();

            }

            await loadProjects();

        } catch (error) {

            console.error(error);

            alert(
                "Nie udało się zapisać projektu."
            );

        } finally {

            submitProjectBtn.disabled = false;
        }
    }
);

// ========================================
// URUCHOMIENIE MODUŁU PROJEKTÓW
// ========================================

// Czekamy na uprawnienia, aby przyciski
// OWNER / MEMBER były poprawnie pokazane
// już przy pierwszym załadowaniu strony.

window.taskFlowPermissionsReady
    .then(() => loadProjects())
    .catch(error => {

        console.error(error);

        alert(
            "Nie udało się wczytać projektów."
        );
    });
