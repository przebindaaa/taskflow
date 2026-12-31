
package com.taskflow.service;

import com.taskflow.model.AppUser;
import com.taskflow.model.Project;
import com.taskflow.model.ProjectMember;

import com.taskflow.repository.AppUserRepository;
import com.taskflow.repository.ProjectMemberRepository;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProjectMemberServiceTest {

    // ========================================
    // REPOZYTORIA MOCKITO
    // ========================================

    private ProjectMemberRepository memberRepository;
    private ProjectRepository projectRepository;
    private AppUserRepository userRepository;
    private TaskRepository taskRepository;

    // Prawdziwy serwis poddawany testom.
    private ProjectMemberService memberService;

    private static final Long PROJECT_ID = 6L;
    private static final Long USER_ID = 11L;
    private static final Long MEMBER_ID = 100L;

    // ========================================
    // PRZYGOTOWANIE TESTOW
    // ========================================

    @BeforeEach
    void setUp() {

        memberRepository =
                mock(ProjectMemberRepository.class);

        projectRepository =
                mock(ProjectRepository.class);

        userRepository =
                mock(AppUserRepository.class);

        taskRepository =
                mock(TaskRepository.class);

        memberService = new ProjectMemberService(
                memberRepository,
                projectRepository,
                userRepository,
                taskRepository
        );
    }

    // ========================================
    // METODY POMOCNICZE
    // ========================================

    private Project prepareProject() {

        Project project = mock(Project.class);

        when(project.getId())
                .thenReturn(PROJECT_ID);

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(project));

        return project;
    }

    private AppUser prepareUser() {

        AppUser user = mock(AppUser.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getFullName())
                .thenReturn("Jan Kowalski");

        when(user.getEmail())
                .thenReturn("member@example.com");

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        return user;
    }

    private ProjectMember createMembership(
            String role
    ) {

        Project project = mock(Project.class);

        when(project.getId())
                .thenReturn(PROJECT_ID);

        AppUser user = mock(AppUser.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getFullName())
                .thenReturn("Jan Kowalski");

        when(user.getEmail())
                .thenReturn("member@example.com");

        ProjectMember member =
                mock(ProjectMember.class);

        when(member.getId())
                .thenReturn(MEMBER_ID);

        when(member.getProject())
                .thenReturn(project);

        when(member.getUser())
                .thenReturn(user);

        when(member.getRole())
                .thenReturn(role);

        return member;
    }

    private void prepareExistingMembership(
            ProjectMember member
    ) {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(true);

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.of(member));
    }

    private void verifyNothingSavedOrDeleted() {

        verify(memberRepository, never())
                .saveAndFlush(any(ProjectMember.class));

        verify(memberRepository, never())
                .save(any(ProjectMember.class));

        verify(memberRepository, never())
                .delete(any(ProjectMember.class));

        verify(memberRepository, never())
                .flush();
    }

    // ========================================
    // TEST 1 - POBIERANIE CZLONKOW
    // ========================================

    @Test
    void shouldReturnProjectMembers() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(true);

        ProjectMember member =
                createMembership("MEMBER");

        when(memberRepository.findByProject_Id(PROJECT_ID))
                .thenReturn(List.of(member));

        List<ProjectMemberService.MemberInfo> result =
                memberService.getProjectMembers(PROJECT_ID);

        assertEquals(1, result.size());

        assertEquals(
                MEMBER_ID,
                result.get(0).id()
        );

        assertEquals(
                PROJECT_ID,
                result.get(0).projectId()
        );

        assertEquals(
                USER_ID,
                result.get(0).userId()
        );

        assertEquals(
                "Jan Kowalski",
                result.get(0).fullName()
        );

        assertEquals(
                "MEMBER",
                result.get(0).role()
        );

        verify(memberRepository)
                .findByProject_Id(PROJECT_ID);
    }

    // ========================================
    // TEST 2 - NIEISTNIEJACY PROJEKT
    // ========================================

    @Test
    void shouldRejectMemberListForMissingProject() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(false);

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.getProjectMembers(
                        PROJECT_ID
                )
        );

        verify(memberRepository, never())
                .findByProject_Id(PROJECT_ID);
    }

    // ========================================
    // TEST 3 - DODAWANIE CZLONKA
    // ========================================

    @Test
    void shouldAddMemberToProject() {

        prepareProject();
        prepareUser();

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(false);

        when(memberRepository.saveAndFlush(
                any(ProjectMember.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        ProjectMemberService.MemberInfo result =
                memberService.addMember(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                );

        assertNotNull(result);

        assertEquals(
                PROJECT_ID,
                result.projectId()
        );

        assertEquals(
                USER_ID,
                result.userId()
        );

        assertEquals(
                "MEMBER",
                result.role()
        );

        verify(memberRepository, times(1))
                .saveAndFlush(any(ProjectMember.class));
    }

    // ========================================
    // TEST 4 - BRAK UZYTKOWNIKA W ZADANIU
    // ========================================

    @Test
    void shouldRejectNullUserId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> memberService.addMember(
                        PROJECT_ID,
                        null,
                        "MEMBER"
                )
        );

        verifyNoInteractions(
                projectRepository,
                userRepository
        );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 5 - NIEPOPRAWNA ROLA
    // ========================================

    @Test
    void shouldRejectInvalidRoleWhenAdding() {

        assertThrows(
                IllegalArgumentException.class,
                () -> memberService.addMember(
                        PROJECT_ID,
                        USER_ID,
                        "ADMIN"
                )
        );

        verifyNoInteractions(
                projectRepository,
                userRepository
        );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 6 - BRAK PROJEKTU
    // ========================================

    @Test
    void shouldRejectAddingToMissingProject() {

        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.addMember(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                )
        );

        verify(userRepository, never())
                .findById(USER_ID);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 7 - NIEISTNIEJACY UZYTKOWNIK
    // ========================================

    @Test
    void shouldRejectAddingMissingUser() {

        prepareProject();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.addMember(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                )
        );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 8 - DUPLIKAT CZLONKOSTWA
    // ========================================

    @Test
    void shouldRejectDuplicateMembership() {

        prepareProject();
        prepareUser();

        when(memberRepository
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> memberService.addMember(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                )
        );

        verify(memberRepository)
                .existsByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 9 - POPRAWNA ZMIANA ROLI
    // ========================================

    @Test
    void shouldUpdateMemberRoleToOwner() {

        ProjectMember member =
                createMembership("MEMBER");

        prepareExistingMembership(member);

        // Symulujemy zapis zmienionego członkostwa.
        when(memberRepository.save(member))
                .thenReturn(member);

        // Po zmianie roli mock powinien
        // zwracac nowa wartosc.
        when(member.getRole())
                .thenReturn("OWNER");

        ProjectMemberService.MemberInfo result =
                memberService.updateMemberRole(
                        PROJECT_ID,
                        USER_ID,
                        "OWNER"
                );

        assertEquals(
                "OWNER",
                result.role()
        );

        verify(member)
                .setRole("OWNER");

        verify(memberRepository, times(1))
                .save(member);
    }

    // ========================================
    // TEST 10 - BLEDNA ROLA PRZY EDYCJI
    // ========================================

    @Test
    void shouldRejectInvalidRoleUpdate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> memberService.updateMemberRole(
                        PROJECT_ID,
                        USER_ID,
                        "INVALID"
                )
        );

        verifyNoInteractions(projectRepository);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 11 - BRAK CZLONKOSTWA
    // ========================================

    @Test
    void shouldRejectUpdatingMissingMember() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(true);

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.updateMemberRole(
                        PROJECT_ID,
                        USER_ID,
                        "OWNER"
                )
        );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 12 - BRAK PROJEKTU PRZY EDYCJI
    // ========================================

    @Test
    void shouldRejectRoleUpdateForMissingProject() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(false);

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.updateMemberRole(
                        PROJECT_ID,
                        USER_ID,
                        "MEMBER"
                )
        );

        verify(memberRepository, never())
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                );

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 13 - USUWANIE CZLONKA
    // ========================================

    @Test
    void shouldRemoveMemberWithoutAssignedTasks() {

        ProjectMember member =
                createMembership("MEMBER");

        prepareExistingMembership(member);

        when(taskRepository
                .existsByProject_IdAndAssignee_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(false);

        memberService.removeMember(
                PROJECT_ID,
                USER_ID
        );

        verify(taskRepository)
                .existsByProject_IdAndAssignee_Id(
                        PROJECT_ID,
                        USER_ID
                );

        verify(memberRepository, times(1))
                .delete(member);

        verify(memberRepository, times(1))
                .flush();

        // Usuwamy czlonkostwo, nie konto użytkownika.
        verifyNoInteractions(userRepository);
    }

    // ========================================
    // TEST 14 - CZLONEK MA PRZYPISANE ZADANIA
    // ========================================

    @Test
    void shouldRejectRemovingMemberWithTasks() {

        ProjectMember member =
                createMembership("MEMBER");

        prepareExistingMembership(member);

        when(taskRepository
                .existsByProject_IdAndAssignee_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(true);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> memberService.removeMember(
                                PROJECT_ID,
                                USER_ID
                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains("przypisane zadania")
        );

        verify(memberRepository, never())
                .delete(member);

        verify(memberRepository, never())
                .flush();
    }

    // ========================================
    // TEST 15 - USUWANIE NIEISTNIEJACEGO
    // ========================================

    @Test
    void shouldRejectRemovingMissingMember() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(true);

        when(memberRepository
                .findByProject_IdAndUser_Id(
                        PROJECT_ID,
                        USER_ID
                ))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.removeMember(
                        PROJECT_ID,
                        USER_ID
                )
        );

        verifyNoInteractions(taskRepository);

        verifyNothingSavedOrDeleted();
    }

    // ========================================
    // TEST 16 - BRAK PROJEKTU PRZY USUWANIU
    // ========================================

    @Test
    void shouldRejectRemovalForMissingProject() {

        when(projectRepository.existsById(PROJECT_ID))
                .thenReturn(false);

        assertThrows(
                NoSuchElementException.class,
                () -> memberService.removeMember(
                        PROJECT_ID,
                        USER_ID
                )
        );

        verifyNoInteractions(taskRepository);

        verifyNothingSavedOrDeleted();
    }
}
