
const MEMBERS_USERS_API = "/api/users";

// ========================================
// ELEMENTY OKNA ZESPOŁU
// ========================================

const membersDialog =
    document.getElementById("membersDialog");

const membersDialogTitle =
    document.getElementById("membersDialogTitle");

const membersProjectName =
    document.getElementById("membersProjectName");

const closeMembersBtn =
    document.getElementById("closeMembersBtn");

const addMemberForm =
    document.getElementById("addMemberForm");

const memberUserSelect =
    document.getElementById("memberUserSelect");

const memberRoleSelect =
    document.getElementById("memberRoleSelect");

const submitMemberBtn =
    document.getElementById("submitMemberBtn");

const projectMembersContainer =
    document.getElementById("projectMembersContainer");

// Aktualnie otwarty projekt
let activeMembersProject = null;

// Zabezpieczenie przed starymi odpowiedziami serwera
let membersViewVersion = 0;

// ========================================
// ADRES API CZŁONKÓW
// ========================================

function membersApiUrl(projectId) {
    return `/api/projects/${projectId}/members`;
}

// ========================================
// NAZWY RÓL
// ========================================

function memberRoleLabel(role) {

    return role === "OWNER"
        ? "Kierownik projektu"
        : "Członek zespołu";
}

// ========================================
// ODCZYT KOMUNIKATU BŁĘDU
// ========================================

async function readMembersError(response) {

    const message = await response.text();

    return message || `Błąd serwera: ${response.status}`;
}

// ========================================
// INICJAŁY UŻYTKOWNIKA
// ========================================

function memberInitials(fullName) {

    return fullName
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(part => part.charAt(0).toUpperCase())
        .join("");
}

// ========================================
// POBIERANIE UŻYTKOWNIKÓW I CZŁONKÓW
// ========================================

async function fetchMembersData(projectId) {

    const [usersResponse, membersResponse] =
        await Promise.all([
            fetch(MEMBERS_USERS_API),
            fetch(membersApiUrl(projectId))
        ]);

    if (!usersResponse.ok) {
        throw new Error(
            await readMembersError(usersResponse)
        );
    }

    if (!membersResponse.ok) {
        throw new Error(
            await readMembersError(membersResponse)
        );
    }

    const users = await usersResponse.json();
    const members = await membersResponse.json();

    return { users, members };
}

// ========================================
// LISTA UŻYTKOWNIKÓW DO DODANIA
// ========================================

function displayAvailableUsers(users, members) {

    memberUserSelect.replaceChildren();

    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = "Wybierz użytkownika";
    placeholder.disabled = true;

    memberUserSelect.appendChild(placeholder);

    const assignedIds = new Set(
        members.map(member => String(member.userId))
    );

    const availableUsers = users.filter(
        user => !assignedIds.has(String(user.id))
    );

    availableUsers.forEach(user => {

        const option = document.createElement("option");
        option.value = String(user.id);
        option.textContent =
            `${user.fullName} (${user.email})`;

        memberUserSelect.appendChild(option);
    });

    memberUserSelect.value = "";

    const hasAvailableUsers = availableUsers.length > 0;

    memberUserSelect.disabled = !hasAvailableUsers;
    submitMemberBtn.disabled = !hasAvailableUsers;

    if (!hasAvailableUsers) {

        placeholder.textContent =
            users.length === 0
                ? "Najpierw dodaj użytkownika w sekcji Zespół"
                : "Wszyscy użytkownicy należą już do projektu";
    }
}

// ========================================
// TWORZENIE KARTY CZŁONKA
// ========================================

function createMemberCard(member, projectId) {

    const card = document.createElement("div");
    card.classList.add("project-member-card");

    const info = document.createElement("div");
    info.classList.add("project-member-info");

    const avatar = document.createElement("div");
    avatar.classList.add("project-member-avatar");
    avatar.textContent =
        memberInitials(member.fullName);

    const details = document.createElement("div");
    details.classList.add("project-member-details");

    const name = document.createElement("strong");
    name.textContent = member.fullName;

    const email = document.createElement("p");
    email.textContent = member.email;

    details.appendChild(name);
    details.appendChild(email);

    info.appendChild(avatar);
    info.appendChild(details);

    card.appendChild(info);

    // Przyciski i wybór roli
    const actions = document.createElement("div");
    actions.classList.add("project-member-actions");

    const roleLabel = document.createElement("label");
    roleLabel.textContent = "Rola:";

    const roleSelect = document.createElement("select");
    roleSelect.setAttribute(
        "aria-label",
        `Rola użytkownika ${member.fullName}`
    );

    const memberOption = document.createElement("option");
    memberOption.value = "MEMBER";
    memberOption.textContent = "Członek zespołu";

    const ownerOption = document.createElement("option");
    ownerOption.value = "OWNER";
    ownerOption.textContent = "Kierownik projektu";

    roleSelect.appendChild(memberOption);
    roleSelect.appendChild(ownerOption);
    roleSelect.value = member.role;

    roleLabel.appendChild(roleSelect);

    // Zmiana roli
    roleSelect.addEventListener("change", async () => {

        const previousRole = member.role;
        const newRole = roleSelect.value;

        roleSelect.disabled = true;
        removeButton.disabled = true;

        try {
            const response = await fetch(
                `${membersApiUrl(projectId)}/${member.userId}/role`,
                {
                    method: "PUT",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify({
                        role: newRole
                    })
                }
            );

            if (!response.ok) {
                throw new Error(
                    await readMembersError(response)
                );
            }

            member.role = newRole;

            await loadMembers(projectId);

        } catch (error) {
            console.error(error);
            alert("Nie udało się zmienić roli: " + error.message);

            roleSelect.value = previousRole;

        } finally {
            roleSelect.disabled = false;
            removeButton.disabled = false;
        }
    });

    actions.appendChild(roleLabel);

    // Usuwanie osoby z projektu
    const removeButton = document.createElement("button");
    removeButton.type = "button";
    removeButton.textContent = "Usuń z zespołu";
    removeButton.classList.add("remove-member-btn");

    removeButton.addEventListener("click", async () => {

        const confirmed = confirm(
            "Czy usunąć użytkownika " +
            member.fullName +
            " z tego projektu?\n\n" +
            "Użytkownik nie zostanie usunięty z TaskFlow."
        );

        if (!confirmed) {
            return;
        }

        roleSelect.disabled = true;
        removeButton.disabled = true;

        try {
            const response = await fetch(
                `${membersApiUrl(projectId)}/${member.userId}`,
                {
                    method: "DELETE"
                }
            );

            if (!response.ok) {
                throw new Error(
                    await readMembersError(response)
                );
            }

            await loadMembers(projectId);

        } catch (error) {
            console.error(error);

            alert(
                "Nie udało się usunąć członka: " +
                error.message
            );

        } finally {
            roleSelect.disabled = false;
            removeButton.disabled = false;
        }
    });

    actions.appendChild(removeButton);
    card.appendChild(actions);

    return card;
}

// ========================================
// WYŚWIETLANIE SKŁADU ZESPOŁU
// ========================================

function displayMemberList(members, projectId) {

    projectMembersContainer.replaceChildren();

    if (members.length === 0) {

        const message = document.createElement("p");
        message.classList.add("members-empty");

        message.textContent =
            "Ten projekt nie ma jeszcze członków zespołu.";

        projectMembersContainer.appendChild(message);
        return;
    }

    members.forEach(member => {

        projectMembersContainer.appendChild(
            createMemberCard(member, projectId)
        );
    });
}

// ========================================
// ODŚWIEŻANIE CZŁONKÓW PROJEKTU
// ========================================

async function loadMembers(projectId) {

    const currentVersion = ++membersViewVersion;

    const data = await fetchMembersData(projectId);

    // Ignorujemy odpowiedź, jeśli otwarto już inny projekt
    if (
        currentVersion !== membersViewVersion ||
        !activeMembersProject ||
        String(activeMembersProject.id) !== String(projectId)
    ) {
        return;
    }

    displayAvailableUsers(data.users, data.members);
    displayMemberList(data.members, projectId);
}

// ========================================
// OTWIERANIE OKNA ZESPOŁU
// ========================================

async function openMembersDialog(project) {

    if (membersDialog.open) {
        membersDialog.close();
    }

    activeMembersProject = project;

    membersDialogTitle.textContent = "Zarządzaj zespołem";
    membersProjectName.textContent =
        "Projekt: " + project.name;

    addMemberForm.reset();
    memberRoleSelect.value = "MEMBER";

    memberUserSelect.disabled = true;
    submitMemberBtn.disabled = true;

    projectMembersContainer.textContent =
        "Ładowanie członków zespołu...";

    membersDialog.showModal();

    try {
        await loadMembers(project.id);

    } catch (error) {
        console.error(error);

        if (
            activeMembersProject &&
            String(activeMembersProject.id) === String(project.id)
        ) {
            projectMembersContainer.textContent =
                "Nie udało się pobrać członków projektu.";

            alert("Błąd pobierania zespołu: " + error.message);
        }
    }
}

// ========================================
// ZAMYKANIE OKNA
// ========================================

closeMembersBtn.addEventListener("click", () => {
    membersDialog.close();
});

membersDialog.addEventListener("close", () => {
    membersViewVersion++;
    activeMembersProject = null;
    addMemberForm.reset();
});

// ========================================
// DODAWANIE CZŁONKA DO PROJEKTU
// ========================================

addMemberForm.addEventListener("submit", async event => {

    event.preventDefault();

    if (!activeMembersProject) {
        return;
    }

    const projectId = activeMembersProject.id;
    const userIdValue = memberUserSelect.value;
    const role = memberRoleSelect.value;

    if (!userIdValue) {
        alert("Wybierz użytkownika.");
        return;
    }

    if (role !== "OWNER" && role !== "MEMBER") {
        alert("Wybierz poprawną rolę.");
        return;
    }

    submitMemberBtn.disabled = true;

    try {
        const response = await fetch(
            membersApiUrl(projectId),
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    userId: Number(userIdValue),
                    role: role
                })
            }
        );

        if (response.status === 409) {
            alert("Ten użytkownik należy już do projektu.");
            await loadMembers(projectId);
            return;
        }

        if (!response.ok) {
            throw new Error(
                await readMembersError(response)
            );
        }

        addMemberForm.reset();
        memberRoleSelect.value = "MEMBER";

        await loadMembers(projectId);

    } catch (error) {
        console.error(error);
        alert(
            "Nie udało się dodać użytkownika: " +
            error.message
        );

    } finally {
        if (activeMembersProject &&
            String(activeMembersProject.id) === String(projectId)) {
            submitMemberBtn.disabled =
                memberUserSelect.disabled;
        }
    }
});
