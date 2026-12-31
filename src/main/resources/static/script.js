
// ========================================
// TASKFLOW - OBSŁUGA ZADAŃ
// ========================================

const TASKS_API_URL = "/api/tasks";

// ========================================
// ELEMENTY STRONY
// ========================================

const taskAddButton =
    document.getElementById("addTaskBtn");

const taskDialog =
    document.getElementById("taskDialog");

const taskForm =
    document.getElementById("taskForm");

const taskCancelButton =
    document.getElementById("cancelTaskBtn");

const taskSubmitButton =
    document.getElementById("submitTaskBtn");

const taskDialogHeading =
    document.getElementById("taskDialogTitle");

const taskTitleInput =
    document.getElementById("taskTitle");

const taskDescriptionInput =
    document.getElementById("taskDescription");

const taskPriorityInput =
    document.getElementById("taskPriority");

const taskDeadlineInput =
    document.getElementById("taskDeadline");

const taskProjectInput =
    document.getElementById("taskProject");

const taskAssigneeInput =
    document.getElementById("taskAssignee");

const taskProjectFilter =
    document.getElementById("projectFilter");

const todoColumn =
    document.getElementById("todoColumn");

const progressColumn =
    document.getElementById("progressColumn");

const doneColumn =
    document.getElementById("doneColumn");

// ========================================
// STAN APLIKACJI
// ========================================

let allTasks = [];

let selectedProjectId = "all";

let editingTaskId = null;

let knownTaskUsers = [];

let taskAssigneeRequestVersion = 0;

// ========================================
// POMOCNICZE FUNKCJE
// ========================================

function taskElement(tag, className, content) {

    const element = document.createElement(tag);

    if (className) {
        element.className = className;
    }

    if (content !== undefined && content !== null) {
        element.textContent = String(content);
    }

    return element;
}

function taskButton(label, className) {

    const button = taskElement(
        "button",
        className,
        label
    );

    button.type = "button";

    return button;
}

function taskGetUserName(userId) {

    if (userId === null || userId === undefined) {
        return "Nieprzypisane";
    }

    const user = knownTaskUsers.find(
        person => String(person.id) === String(userId)
    );

    return user
        ? user.fullName
        : `Użytkownik #${userId}`;
}

function taskGetInitials(name) {

    return name
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(part => part.charAt(0).toUpperCase())
        .join("");
}

function taskFormatDeadline(deadline) {

    if (!deadline) {
        return "Brak terminu";
    }

    const parts = deadline.split("-");

    if (parts.length !== 3) {
        return deadline;
    }

    return `${parts[2]}.${parts[1]}.${parts[0]}`;
}

async function taskReadError(response) {

    const message = await response.text();

    return message ||
        `Serwer zwrócił błąd ${response.status}.`;
}

// ========================================
// POBIERANIE UŻYTKOWNIKÓW
// ========================================

async function loadTaskUsers() {

    const response = await fetch("/api/users");

    if (!response.ok) {
        throw new Error(
            "Nie udało się pobrać użytkowników."
        );
    }

    knownTaskUsers = await response.json();

    return knownTaskUsers;
}

// ========================================
// TWORZENIE KARTY ZADANIA
// ========================================

function createTaskCard(task) {

    const card = taskElement(
        "div",
        "task-card"
    );

    card.dataset.taskId = String(task.id);

    // Tytuł
    const title = taskElement(
        "h4",
        "task-card-title",
        task.title
    );

    card.appendChild(title);

    // Opis
    if (task.description) {

        const description = taskElement(
            "p",
            "task-card-description",
            task.description
        );

        card.appendChild(description);
    }

    // Priorytet
    const priority = taskElement(
        "p",
        "task-card-priority",
        "Priorytet: " + task.priority
    );

    card.appendChild(priority);

    // Termin
    const deadline = taskElement(
        "p",
        "task-card-deadline",
        "Termin: " + taskFormatDeadline(task.deadline)
    );

    card.appendChild(deadline);

    // OSOBA ODPOWIEDZIALNA
    const assignee = taskElement(
        "div",
        "task-card-assignee"
    );

    if (task.assigneeId !== null &&
            task.assigneeId !== undefined) {

        const name = taskGetUserName(task.assigneeId);

        const avatar = taskElement(
            "span",
            "task-assignee-avatar",
            taskGetInitials(name)
        );

        const text = taskElement(
            "span",
            "task-assignee-name",
            name
        );

        assignee.appendChild(avatar);
        assignee.appendChild(text);

    } else {

        const icon = taskElement(
            "span",
            "task-assignee-unassigned-icon",
            "○"
        );

        const text = taskElement(
            "span",
            "task-assignee-unassigned",
            "Bez przypisanej osoby"
        );

        assignee.appendChild(icon);
        assignee.appendChild(text);
    }

    card.appendChild(assignee);

    // ========================================
    // ZMIANA STATUSU
    // ========================================

    const statusLabel = taskElement(
        "label",
        "task-status-label",
        "Status:"
    );

    const statusSelect = document.createElement("select");

    statusSelect.className = "task-status-select";
    statusSelect.setAttribute(
        "aria-label",
        "Status zadania: " + task.title
    );

    const statuses = [
        { value: "todo", label: "Do zrobienia" },
        { value: "progress", label: "W trakcie" },
        { value: "done", label: "Zakończone" }
    ];

    statuses.forEach(status => {

        const option = document.createElement("option");

        option.value = status.value;
        option.textContent = status.label;

        statusSelect.appendChild(option);
    });

    statusSelect.value = task.status || "todo";

    statusSelect.addEventListener(
        "change",
        async () => {

            const previousStatus = task.status;

            statusSelect.disabled = true;

            try {

                const response = await fetch(
                    `${TASKS_API_URL}/${task.id}/status`,
                    {
                        method: "PATCH",
                        headers: {
                            "Content-Type": "application/json"
                        },
                        body: JSON.stringify({
                            status: statusSelect.value
                        })
                    }
                );

                if (!response.ok) {
                    throw new Error(
                        await taskReadError(response)
                    );
                }

                await loadTasks();

            } catch (error) {

                console.error(error);

                statusSelect.value = previousStatus;

                alert(
                    "Nie udało się zmienić statusu: " +
                    error.message
                );

            } finally {

                statusSelect.disabled = false;
            }
        }
    );

    statusLabel.appendChild(statusSelect);
    card.appendChild(statusLabel);

    // ========================================
    // PRZYCISKI
    // ========================================

    const actions = taskElement(
        "div",
        "task-card-actions"
    );

    const editButton = taskButton(
        "Edytuj",
        "task-edit-btn"
    );

    editButton.addEventListener("click", async () => {

        await openEditTaskDialog(task);
    });

    const deleteButton = taskButton(
        "Usuń",
        "task-delete-btn"
    );

    deleteButton.addEventListener("click", async () => {

        const confirmed = confirm(
            "Czy na pewno chcesz usunąć zadanie: " +
            task.title + "?"
        );

        if (!confirmed) {
            return;
        }

        editButton.disabled = true;
        deleteButton.disabled = true;

        try {

            const response = await fetch(
                `${TASKS_API_URL}/${task.id}`,
                { method: "DELETE" }
            );

            if (response.status === 404) {

                alert("To zadanie już nie istnieje.");

                await loadTasks();
                return;
            }

            if (!response.ok) {

                throw new Error(
                    await taskReadError(response)
                );
            }

            await loadTasks();

        } catch (error) {

            console.error(error);

            alert(
                "Nie udało się usunąć zadania: " +
                error.message
            );

        } finally {

            editButton.disabled = false;
            deleteButton.disabled = false;
        }
    });

    actions.appendChild(editButton);
    actions.appendChild(deleteButton);

    card.appendChild(actions);

    return card;
}

// ========================================
// WYŚWIETLANIE TABLICY KANBAN
// ========================================

function clearTaskColumn(column) {

    Array.from(column.children).forEach(child => {

        if (child.tagName !== "H3") {
            child.remove();
        }
    });
}

function displayTasks() {

    clearTaskColumn(todoColumn);
    clearTaskColumn(progressColumn);
    clearTaskColumn(doneColumn);

    const filteredTasks = allTasks.filter(task => {

        if (selectedProjectId === "all") {
            return true;
        }

        if (selectedProjectId === "unassigned") {

            return task.projectId === null ||
                task.projectId === undefined;
        }

        return String(task.projectId) ===
            String(selectedProjectId);
    });

    const columns = {
        todo: todoColumn,
        progress: progressColumn,
        done: doneColumn
    };

    const counts = {
        todo: 0,
        progress: 0,
        done: 0
    };

    filteredTasks.forEach(task => {

        const status = columns[task.status]
            ? task.status
            : "todo";

        columns[status].appendChild(
            createTaskCard(task)
        );

        counts[status]++;
    });

    // Komunikat w pustych kolumnach
    Object.entries(columns).forEach(
        ([status, column]) => {

            if (counts[status] === 0) {

                column.appendChild(
                    taskElement(
                        "p",
                        "task-empty-message",
                        "Brak zadań"
                    )
                );
            }
        }
    );
}

// ========================================
// POBIERANIE ZADAŃ
// ========================================

async function loadTasks() {

    const response = await fetch(TASKS_API_URL);

    if (!response.ok) {
        throw new Error(
            await taskReadError(response)
        );
    }

    allTasks = await response.json();

    // Nazwiska pobieramy niezależnie od zadań
    try {
        await loadTaskUsers();
    } catch (error) {
        console.warn(
            "Nie udało się odświeżyć nazw użytkowników.",
            error
        );
    }

    displayTasks();

    return allTasks;
}

// ========================================
// FILTR PROJEKTÓW
// ========================================

taskProjectFilter.addEventListener("change", () => {

    selectedProjectId =
        taskProjectFilter.value || "all";

    displayTasks();
});

// ========================================
// OPCJE PROJEKTÓW W FORMULARZU
// ========================================

async function loadTaskProjectOptions(
        selectedId = null,
        allowNoProject = false) {

    const response = await fetch("/api/projects");

    if (!response.ok) {
        throw new Error(
            "Nie udało się pobrać projektów."
        );
    }

    const projects = await response.json();

    taskProjectInput.replaceChildren();

    const placeholder = document.createElement("option");

    placeholder.value = "";
    placeholder.textContent = allowNoProject
        ? "Bez projektu"
        : "Wybierz projekt";

    placeholder.disabled = !allowNoProject;

    taskProjectInput.appendChild(placeholder);

    projects.forEach(project => {

        const option = document.createElement("option");

        option.value = String(project.id);
        option.textContent = project.name;

        taskProjectInput.appendChild(option);
    });

    if (selectedId !== null &&
            selectedId !== undefined) {

        const exists = projects.some(
            project =>
                String(project.id) === String(selectedId)
        );

        taskProjectInput.value = exists
            ? String(selectedId)
            : "";

    } else {

        taskProjectInput.value = "";
    }

    return projects;
}

// ========================================
// OPCJE OSÓB ODPOWIEDZIALNYCH
// ========================================

async function loadTaskAssigneeOptions(
        projectId,
        selectedAssigneeId = null) {

    const requestVersion =
        ++taskAssigneeRequestVersion;

    taskAssigneeInput.replaceChildren();

    const emptyOption = document.createElement("option");

    emptyOption.value = "";
    emptyOption.textContent = "Bez przypisanej osoby";

    taskAssigneeInput.appendChild(emptyOption);

    taskAssigneeInput.value = "";

    // Bez projektu nie pobieramy użytkowników
    if (!projectId) {

        taskAssigneeInput.disabled = true;
        return;
    }

    taskAssigneeInput.disabled = true;

    const response = await fetch(
        `/api/projects/${projectId}/members`
    );

    if (!response.ok) {

        throw new Error(
            "Nie udało się pobrać członków projektu."
        );
    }

    const members = await response.json();

    // Ignorujemy nieaktualną odpowiedź serwera
    if (requestVersion !== taskAssigneeRequestVersion) {
        return;
    }

    members.forEach(member => {

        const option = document.createElement("option");

        option.value = String(member.userId);

        option.textContent =
            member.fullName +
            " (" +
            (member.role === "OWNER"
                ? "Kierownik"
                : "Członek zespołu") +
            ")";

        taskAssigneeInput.appendChild(option);
    });

    if (selectedAssigneeId !== null &&
            selectedAssigneeId !== undefined) {

        const exists = members.some(
            member =>
                String(member.userId) ===
                String(selectedAssigneeId)
        );

        if (exists) {
            taskAssigneeInput.value =
                String(selectedAssigneeId);
        }
    }

    taskAssigneeInput.disabled = false;
}

// ========================================
// ZMIANA PROJEKTU W FORMULARZU
// ========================================

taskProjectInput.addEventListener(
    "change",
    async () => {

        try {

            await loadTaskAssigneeOptions(
                taskProjectInput.value
            );

        } catch (error) {

            console.error(error);

            alert(
                "Nie udało się załadować członków projektu."
            );
        }
    }
);

// ========================================
// OTWIERANIE FORMULARZA NOWEGO ZADANIA
// ========================================

taskAddButton.addEventListener(
    "click",
    async () => {

        editingTaskId = null;

        taskForm.reset();

        taskProjectInput.disabled = false;
        taskProjectInput.required = true;

        taskDialogHeading.textContent =
            "Nowe zadanie";

        taskSubmitButton.textContent =
            "Dodaj zadanie";

        taskAssigneeInput.disabled = true;

        taskDialog.showModal();

        try {

            let projectId = null;

            if (selectedProjectId !== "all" &&
                    selectedProjectId !== "unassigned") {

                projectId = selectedProjectId;
            }

            await loadTaskProjectOptions(projectId);

            await loadTaskAssigneeOptions(
                taskProjectInput.value
            );

        } catch (error) {

            console.error(error);

            alert(
                "Nie udało się przygotować formularza: " +
                error.message
            );
        }
    }
);

// ========================================
// EDYCJA ZADANIA
// ========================================

async function openEditTaskDialog(task) {

    editingTaskId = task.id;

    taskForm.reset();

    taskTitleInput.value = task.title;

    taskDescriptionInput.value =
        task.description || "";

    taskPriorityInput.value = task.priority;

    taskDeadlineInput.value =
        task.deadline || "";

    taskDialogHeading.textContent =
        "Edytuj zadanie";

    taskSubmitButton.textContent =
        "Zapisz zmiany";

    // Projekt istniejącego zadania pozostaje
    // bez zmian podczas edycji
    taskProjectInput.disabled = true;
    taskProjectInput.required = false;

    taskAssigneeInput.disabled = true;

    taskDialog.showModal();

    try {

        await loadTaskProjectOptions(
            task.projectId,
            true
        );

        await loadTaskAssigneeOptions(
            task.projectId,
            task.assigneeId
        );

    } catch (error) {

        console.error(error);

        alert(
            "Nie udało się wczytać danych projektu: " +
            error.message
        );
    }
}

// ========================================
// ANULOWANIE FORMULARZA
// ========================================

taskCancelButton.addEventListener("click", () => {

    taskDialog.close();
});

taskDialog.addEventListener("close", () => {

    taskAssigneeRequestVersion++;

    editingTaskId = null;

    taskForm.reset();

    taskProjectInput.disabled = false;
    taskProjectInput.required = true;

    taskAssigneeInput.disabled = false;
});

// ========================================
// ZAPISYWANIE ZADANIA
// ========================================

taskForm.addEventListener(
    "submit",
    async event => {

        event.preventDefault();

        const title = taskTitleInput.value.trim();

        const description =
            taskDescriptionInput.value.trim();

        const priority = taskPriorityInput.value;

        const deadline = taskDeadlineInput.value;

        const isEditing = editingTaskId !== null;

        const projectIdValue = taskProjectInput.value;

        const assigneeIdValue =
            taskAssigneeInput.value;

        if (!title || title.length > 100) {

            alert(
                "Nazwa zadania musi mieć od 1 do 100 znaków."
            );

            return;
        }

        if (!["Niski", "Średni", "Wysoki"]
                .includes(priority)) {

            alert("Wybierz poprawny priorytet.");
            return;
        }

        if (!deadline) {

            alert("Wybierz termin wykonania.");
            return;
        }

        if (!isEditing && !projectIdValue) {

            alert("Wybierz projekt.");
            return;
        }

        const taskData = {
            title,
            description,
            priority,
            deadline,

            projectId: projectIdValue
                ? Number(projectIdValue)
                : null,

            assigneeId: assigneeIdValue
                ? Number(assigneeIdValue)
                : null
        };

        const url = isEditing
            ? `${TASKS_API_URL}/${editingTaskId}`
            : TASKS_API_URL;

        taskSubmitButton.disabled = true;

        try {

            const response = await fetch(url, {

                method: isEditing ? "PUT" : "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(taskData)
            });

            if (!response.ok) {

                throw new Error(
                    await taskReadError(response)
                );
            }

            taskDialog.close();

            await loadTasks();

        } catch (error) {

            console.error(error);

            alert(
                "Nie udało się zapisać zadania: " +
                error.message
            );

        } finally {

            taskSubmitButton.disabled = false;
        }
    }
);

// ========================================
// START MODUŁU ZADAŃ
// ========================================

loadTasks().catch(error => {

    console.error(error);

    alert(
        "Nie udało się pobrać zadań: " +
        error.message
    );
});
