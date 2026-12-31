## TaskFlow - podsumowanie testow automatycznych

**Data raportu:** 14.12.2026 22:38

## 1. Wyniki zbiorcze

| Metryka         | Wynik |
|-----------------|------:|
| Klasy testowe   |    21 |
| Wszystkie testy |   166 |
| Zaliczone testy |   166 |
| Niepowodzenia   |     0 |
| Bledy           |     0 |
| Pominiete testy |     0 |

## 2. Wyniki poszczegolnych klas

| Klasa testowa                                            | Testy | Niepowodzenia | Bledy | Pominięte |
|----------------------------------------------------------|------:|--------------:|------:|----------:|
| com.taskflow.config.ProjectMembersSecurityTest           |     9 |             0 |     0 |         0 |
| com.taskflow.config.SecurityHttpTest                     |     4 |             0 |     0 |         0 |
| com.taskflow.controller.CurrentPermissionsControllerTest |     6 |             0 |     0 |         0 |
| com.taskflow.controller.CurrentPermissionsHttpTest       |     4 |             0 |     0 |         0 |
| com.taskflow.controller.ProjectControllerHttpTest        |     9 |             0 |     0 |         0 |
| com.taskflow.controller.ProjectMemberControllerHttpTest  |    12 |             0 |     0 |         0 |
| com.taskflow.controller.TaskValidationHttpTest           |     6 |             0 |     0 |         0 |
| com.taskflow.service.AdminAccessServiceTest              |     4 |             0 |     0 |         0 |
| com.taskflow.service.LoginAccountServiceTest             |     3 |             0 |     0 |         0 |
| com.taskflow.service.ProjectAccessServiceTest            |    12 |             0 |     0 |         0 |
| com.taskflow.service.ProjectMemberServiceTest            |    16 |             0 |     0 |         0 |
| com.taskflow.service.ProjectOwnerAuthorizationTest       |     8 |             0 |     0 |         0 |
| com.taskflow.service.ProjectServiceTest                  |    12 |             0 |     0 |         0 |
| com.taskflow.service.ProjectVisibilityServiceTest        |     9 |             0 |     0 |         0 |
| com.taskflow.service.TaskAssigneeServiceTest             |     8 |             0 |     0 |         0 |
| com.taskflow.service.TaskDeletionServiceTest             |     8 |             0 |     0 |         0 |
| com.taskflow.service.TaskProjectIntegrityTest            |     7 |             0 |     0 |         0 |
| com.taskflow.service.TaskServiceValidationTest           |     9 |             0 |     0 |         0 |
| com.taskflow.service.TaskStatusServiceTest               |    10 |             0 |     0 |         0 |
| com.taskflow.service.TaskVisibilityServiceTest           |     9 |             0 |     0 |         0 |
| com.taskflow.TaskflowApplicationTests                    |     1 |             0 |     0 |         0 |

## 3. Metodyka

Wyniki pobrano z raportow Maven Surefire.

W projekcie wykorzystano JUnit, Mockito, MockMvc i Spring Security Test.

Raport zawiera wyniki testow wykonanych przez Maven.
Nie stanowi pomiaru procentowego pokrycia kodu.

## 4. Zrodlo

Opracowanie wlasne na podstawie plikow
target/surefire-reports/TEST-*.xml.