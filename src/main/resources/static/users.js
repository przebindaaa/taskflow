
const USERS_API_URL = "/api/users";

// ========================================
// ELEMENTY STRONY
// ========================================

const addUserBtn =
    document.getElementById("addUserBtn");

const userDialog =
    document.getElementById("userDialog");

const userForm =
    document.getElementById("userForm");

const cancelUserBtn =
    document.getElementById("cancelUserBtn");

const submitUserBtn =
    document.getElementById("submitUserBtn");

const userDialogTitle =
    document.getElementById("userDialogTitle");

const userFullNameInput =
    document.getElementById("userFullName");

const userEmailInput =
    document.getElementById("userEmail");

const usersContainer =
    document.getElementById("usersContainer");

let editingUserId = null;

// ========================================
// POMOCNICZE FUNKCJE
// ========================================

function getUserInitials(fullName) {

    return (fullName || "")
        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(part =>
            part.charAt(0).toUpperCase()
        )
        .join("");
}

// ========================================
// TWORZENIE KARTY UŻYTKOWNIKA
// ========================================

function createUserCard(user) {

    const card = document.createElement("div");
    card.classList.add("user-card");

    const userInfo =
        document.createElement("div");

    userInfo.classList.add("user-info");

    const avatar =
        document.createElement("div");

    avatar.classList.add("user-avatar");

    avatar.textContent =
        getUserInitials(user.fullName);

    userInfo.appendChild(avatar);

    const details =
        document.createElement("div");

    details.classList.add("user-details");

    const name = document.createElement("h3");
    name.textContent = user.fullName;

    const email = document.createElement("p");
    email.textContent = user.email;

    details.appendChild(name);
    details.appendChild(email);

    userInfo.appendChild(details);
    card.appendChild(userInfo);

    // ========================================
    // PRZYCISKI TYLKO DLA ADMIN
    // ========================================

    if (canManageTaskFlowUsers()) {

        const actions =
            document.createElement("div");

        actions.classList.add("user-actions");

        // PRZYCISK EDYTUJ
        const editButton =
            document.createElement("button");

        editButton.type = "button";
        editButton.textContent = "Edytuj";

        editButton.classList.add(
            "edit-user-btn"
        );

        editButton.addEventListener("click", () => {

            if (!canManageTaskFlowUsers()) {
                return;
            }

            openEditUserDialog(user);
        });

        actions.appendChild(editButton);

        // PRZYCISK USUŃ
        const deleteButton =
            document.createElement("button");

        deleteButton.type = "button";
        deleteButton.textContent = "Usuń";

        deleteButton.classList.add(
            "delete-user-btn"
        );

        deleteButton.addEventListener(
            "click",
            async () => {

                if (!canManageTaskFlowUsers()) {

                    alert(
                        "Nie masz uprawnień " +
                        "do usuwania użytkowników."
                    );

                    return;
                }

                const confirmed = confirm(
                    "Czy na pewno chcesz usunąć użytkownika: " +
                    user.fullName + "?"
                );

                if (!confirmed) {
                    return;
                }

                deleteButton.disabled = true;
                editButton.disabled = true;

                try {

                    const response = await fetch(
                        `${USERS_API_URL}/${user.id}`,
                        {
                            method: "DELETE"
                        }
                    );

                    if (response.status === 403) {

                        alert(
                            "Nie masz uprawnień " +
                            "do usunięcia użytkownika."
                        );

                        return;
                    }

                    if (response.status === 404) {

                        alert(
                            "Ten użytkownik już nie istnieje."
                        );

                        await loadUsers();
                        return;
                    }

                    // ========================================
                    // POPRAWKA 55A:
                    // POKAZUJEMY POWÓD BLOKADY Z SERWERA
                    // ========================================

                    if (response.status === 409) {

                        const reason =
                            (await response.text()).trim();

                        alert(
                            reason ||
                            "Nie można usunąć użytkownika, " +
                            "ponieważ jest powiązany " +
                            "z innymi danymi."
                        );

                        return;
                    }

                    if (!response.ok) {

                        throw new Error(
                            "Nie udało się usunąć użytkownika."
                        );
                    }

                    await loadUsers();

                } catch (error) {

                    console.error(error);

                    alert(
                        "Wystąpił błąd podczas " +
                        "usuwania użytkownika."
                    );

                } finally {

                    deleteButton.disabled = false;
                    editButton.disabled = false;
                }
            }
        );

        actions.appendChild(deleteButton);
        card.appendChild(actions);
    }

    return card;
}

// ========================================
// WYŚWIETLANIE UŻYTKOWNIKÓW
// ========================================

function displayUsers(users) {

    usersContainer.replaceChildren();

    if (users.length === 0) {

        const message =
            document.createElement("p");

        message.classList.add("users-empty");

        message.textContent =
            "Nie ma jeszcze użytkowników.";

        usersContainer.appendChild(message);
        return;
    }

    users.forEach(user => {

        usersContainer.appendChild(
            createUserCard(user)
        );
    });
}

// ========================================
// POBIERANIE UŻYTKOWNIKÓW
// ========================================

async function loadUsers() {

    const response = await fetch(USERS_API_URL);

    if (!response.ok) {

        throw new Error(
            "Nie udało się pobrać użytkowników."
        );
    }

    const users = await response.json();

    displayUsers(users);

    return users;
}

// ========================================
// NOWY UŻYTKOWNIK - TYLKO ADMIN
// ========================================

addUserBtn.addEventListener("click", () => {

    if (!canManageTaskFlowUsers()) {

        alert(
            "Tylko administrator może " +
            "dodawać użytkowników."
        );

        return;
    }

    editingUserId = null;

    userForm.reset();

    userDialogTitle.textContent =
        "Nowy użytkownik";

    submitUserBtn.textContent =
        "Dodaj użytkownika";

    userDialog.showModal();
});

// ========================================
// EDYCJA UŻYTKOWNIKA - TYLKO ADMIN
// ========================================

function openEditUserDialog(user) {

    if (!canManageTaskFlowUsers()) {

        alert(
            "Nie masz uprawnień " +
            "do edycji użytkowników."
        );

        return;
    }

    editingUserId = user.id;

    userFullNameInput.value = user.fullName;
    userEmailInput.value = user.email;

    userDialogTitle.textContent =
        "Edytuj użytkownika";

    submitUserBtn.textContent =
        "Zapisz zmiany";

    userDialog.showModal();
}

// ========================================
// ANULOWANIE FORMULARZA
// ========================================

cancelUserBtn.addEventListener("click", () => {
    userDialog.close();
});

userDialog.addEventListener("close", () => {

    editingUserId = null;
    userForm.reset();
});

// ========================================
// ZAPISYWANIE UŻYTKOWNIKA
// ========================================

userForm.addEventListener(
    "submit",
    async event => {

        event.preventDefault();

        if (!canManageTaskFlowUsers()) {

            alert(
                "Tylko administrator może " +
                "zapisywać użytkowników."
            );

            return;
        }

        const fullName =
            userFullNameInput.value.trim();

        const email =
            userEmailInput.value
                .trim()
                .toLowerCase();

        if (!fullName || fullName.length > 100) {

            alert(
                "Imię i nazwisko musi mieć " +
                "od 1 do 100 znaków."
            );

            return;
        }

        if (
            !email ||
            email.length > 150 ||
            !userEmailInput.checkValidity()
        ) {

            alert("Podaj poprawny adres e-mail.");
            return;
        }

        const user = {
            fullName,
            email
        };

        const isEditing = editingUserId !== null;

        const url = isEditing
            ? `${USERS_API_URL}/${editingUserId}`
            : USERS_API_URL;

        const method = isEditing ? "PUT" : "POST";

        submitUserBtn.disabled = true;

        try {

            const response = await fetch(url, {

                method,

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(user)
            });

            if (response.status === 403) {

                alert(
                    "Nie masz uprawnień " +
                    "do zapisywania użytkowników."
                );

                return;
            }

            if (response.status === 409) {

                alert(
                    "Ten adres e-mail jest już używany " +
                    "przez innego użytkownika."
                );

                return;
            }

            if (response.status === 400) {

                const message =
                    await response.text();

                alert(
                    message ||
                    "Niepoprawne dane użytkownika."
                );

                return;
            }

            if (response.status === 404) {

                alert(
                    "Nie znaleziono edytowanego użytkownika."
                );

                await loadUsers();
                return;
            }

            if (!response.ok) {

                throw new Error(
                    "Nie udało się zapisać użytkownika."
                );
            }

            userDialog.close();

            await loadUsers();

        } catch (error) {

            console.error(error);

            alert(
                "Wystąpił błąd podczas " +
                "zapisywania użytkownika."
            );

        } finally {

            submitUserBtn.disabled = false;
        }
    }
);

// ========================================
// URUCHOMIENIE MODUŁU UŻYTKOWNIKÓW
// ========================================

// Najpierw pobieramy uprawnienia,
// żeby przyciski administratora
// nie pojawiały się zwykłym użytkownikom.

window.taskFlowPermissionsReady
    .then(() => loadUsers())
    .catch(error => {

        console.error(error);

        usersContainer.textContent =
            "Nie udało się pobrać użytkowników.";

        alert(
            "Nie udało się wczytać zespołu."
        );
    });
