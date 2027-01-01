package com.codingonapotato.illuminactivity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationCategoryException;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationException;
import com.codingonapotato.illuminactivity.application.exception.InactiveApplicationCategoryException;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.category.CategoryRepository;
import com.codingonapotato.illuminactivity.category.exception.InactiveCategoryException;
import com.codingonapotato.illuminactivity.process.ProcessService;
import oshi.software.os.OSProcess;

@DataJpaTest
@Import(ApplicationServiceImpl.class)
public class ApplicationServiceImplTests {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ApplicationHasCategoryRepository applicationCategoryRepository;

    @MockitoBean
    private ProcessService processService;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private List<Application> seedApplications = List.of(
        new Application("C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe", "Google Chrome", true),
        new Application("C:\\Example\\blitz.exe", "Blitz", true),
        new Application("C:\\Example\\notepad.exe", "Notepad", false)
    );

    private List<Category> seedCategories = List.of(
        new Category("productivity", "#eb4034"),
        new Category("entertainment", "#eb4034")
    );

    @BeforeEach
    void setup() {
        transactionTemplate.executeWithoutResult(status -> {
            seedApplications.forEach(entityManager::persist);
            seedCategories.forEach(entityManager::persist);
        });
    }

    @AfterEach
    void teardown() {
        transactionTemplate.executeWithoutResult(status -> {
            applicationCategoryRepository.deleteAll();
            applicationRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    @Nested
    class GetTrackedApplicationsTests {

        @Test
        @DisplayName("should return only tracked applications")
        void shouldReturnOnlyTrackedApplications() {
            int expectedSize = 2;
            List<Application> applications = applicationService.getTrackedApplications();

            assertEquals(expectedSize, applications.size());
            seedApplications.forEach((seedApplication) -> {
                if (seedApplication.getTracked())
                    assertTrue(applications.contains(seedApplication));
                else
                    assertFalse(applications.contains(seedApplication));
            });
        }
    }
    
    @Nested
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    class GetAllApplicationsTests {        
        @Test
        @DisplayName("should return seed applications")
        void shouldReturnSeedApplications() {
            when(processService.getUserProcesses()).thenReturn(List.of());

            List<Application> applications = applicationService.getAllApplications();
            List<Application> copySeedApplications = new ArrayList<>(seedApplications);
            copySeedApplications.sort(Comparator.comparing(Application::getProductName, String.CASE_INSENSITIVE_ORDER));
            
            assertTrue(copySeedApplications.size() == applications.size());
            assertEquals(copySeedApplications, applications);
        }
        
        @Test
        @DisplayName("should return all applications (no duplicates)")
        void shouldReturnAllApplicationsNoDuplicates() {
            String mockPath = "C://mock";
            String mockName = "mock app";
            
            OSProcess mockProcess = mock(OSProcess.class);
            when(mockProcess.getPath()).thenReturn(mockPath);
            when(mockProcess.getName()).thenReturn(mockName);

            when(processService.getUserProcesses()).thenReturn(List.of(mockProcess));

            List<Application> applications = applicationService.getAllApplications();

            int expectedSize = seedApplications.size() + 1;
            assertTrue(expectedSize == applications.size());
            applications.forEach(application -> {
                assertTrue(seedApplications.contains(application) || 
                    (application.getPath().equals(mockPath) && application.getProductName().equals(mockName)));
            });
        }

        @Test
        @DisplayName("should return all applications (with duplicates)")
        void shouldReturnAllApplicationsWithDuplicates() {
            String mockPath = seedApplications.getFirst().getPath();
            String mockName = seedApplications.getFirst().getProductName();
            
            OSProcess mockProcess = mock(OSProcess.class);
            when(mockProcess.getPath()).thenReturn(mockPath);
            when(mockProcess.getName()).thenReturn(mockName);

            when(processService.getUserProcesses()).thenReturn(List.of(mockProcess));

            List<Application> applications = applicationService.getAllApplications();
            List<Application> copySeedApplications = new ArrayList<>(seedApplications);
            copySeedApplications.sort(Comparator.comparing(Application::getProductName, String.CASE_INSENSITIVE_ORDER));
        
            assertTrue(copySeedApplications.size() == applications.size());
            assertEquals(copySeedApplications, applications);
        }
    }

    @Nested
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    class GetForegroundApplicationTests {

        @Test
        @DisplayName("should return the matching persisted application")
        void shouldReturnMatchingApplication() {
            Application seedApplication = seedApplications.get(0);
            OSProcess mockProcess = mock(OSProcess.class);
            when(mockProcess.getPath()).thenReturn(seedApplication.getPath());
            when(mockProcess.getName()).thenReturn(seedApplication.getProductName());
            when(processService.getForegroundProcess()).thenReturn(Optional.of(mockProcess));
            when(processService.getUserProcesses()).thenReturn(List.of());

            Application application = applicationService.getForegroundApplication().orElseThrow();

            assertEquals(seedApplication, application);
        }

        @Test
        @DisplayName("should return an untracked application when the foreground process PID could not be matched to a user application")
        void shouldReturnUntrackedApplicationForUnknownProcess() {
            String mockPath = "C:\\Example\\unknown.exe";
            String mockName = "Unknown";
            OSProcess mockProcess = mock(OSProcess.class);
            when(mockProcess.getPath()).thenReturn(mockPath);
            when(mockProcess.getName()).thenReturn(mockName);
            when(processService.getForegroundProcess()).thenReturn(Optional.of(mockProcess));
            when(processService.getUserProcesses()).thenReturn(List.of());

            Application application = applicationService.getForegroundApplication().orElseThrow();

            assertEquals(mockPath, application.getPath());
            assertEquals(mockName, application.getProductName());
            assertFalse(application.getTracked());
        }

        @Test
        @DisplayName("should return an empty optional when no window is in the foreground")
        void shouldReturnEmptyWithoutForegroundProcess() {
            when(processService.getForegroundProcess()).thenReturn(Optional.empty());
            when(processService.getUserProcesses()).thenReturn(List.of());

            assertTrue(applicationService.getForegroundApplication().isEmpty());
        }
    }

    @Nested
    class CreateApplicationTests {

        @Test
        @DisplayName("should persist an application and return its id")
        void shouldPersistApplication() {
            String path = "C:\\Example\\mock.exe";
            String productName = "Mock App";

            UUID id = applicationService.createApplication(path, productName, true);

            Application created = applicationRepository.findById(id).orElseThrow();
            assertEquals(path, created.getPath());
            assertEquals(productName, created.getProductName());
            assertTrue(created.getTracked());
        }

        @Test
        @DisplayName("should reject a path that is already persisted")
        void shouldRejectDuplicatePath() {
            assertThrows(DuplicateApplicationException.class,
                () -> applicationService.createApplication(seedApplications.get(0).getPath(), "Another name", true));
        }
    }

    @Nested
    class GetActiveCategoriesTests {

        @Test
        @DisplayName("should return active application-category pairs")
        void shouldReturnActiveApplicationCategoryPairs() {
            Application target = seedApplications.get(0);
            Category seedCategory1 = seedCategories.get(0);
            Category seedCategory2 = seedCategories.get(1);

            ApplicationHasCategory activeApplicationCategory =
                new ApplicationHasCategory(target, seedCategory1);
            ApplicationHasCategory inactiveApplicationCategory =
                new ApplicationHasCategory(target, seedCategory2);
            inactiveApplicationCategory.setDeletedAt(Instant.now());
            entityManager.persist(activeApplicationCategory);
            entityManager.persist(inactiveApplicationCategory);
            entityManager.flush();

            List<Category> categories = applicationService.getActiveCategories(target);
            assertEquals(List.of(seedCategory1), categories);
        }

        @Test
        @DisplayName("should not return active application-category pairs for a soft deleted category")
        void shouldNotReturnActiveApplicationCategoryPairForInactiveCategories() {
            Application target = seedApplications.get(0);
            Category inactiveCategory = seedCategories.get(1);

            ApplicationHasCategory applicationCategory1 =
                new ApplicationHasCategory(target, seedCategories.get(0));
            ApplicationHasCategory applicationCategory2 =
                new ApplicationHasCategory(target, inactiveCategory);
            inactiveCategory.setDeletedAt(Instant.now());
            entityManager.persist(inactiveCategory);
            entityManager.persist(applicationCategory1);
            entityManager.persist(applicationCategory2);
            entityManager.flush();

            List<Category> categories = applicationService.getActiveCategories(target);
            assertEquals(List.of(seedCategories.get(0)), categories);
        }
    }

    @Nested
    class GetAllCategoriesTests {

        @Test
        @DisplayName("should return active and inactive application-category pairs")
        void shouldReturnAllApplicationCategoryPairs() {
            Application target = seedApplications.get(0);
            Category seedCategory1 = seedCategories.get(0);
            Category seedCategory2 = seedCategories.get(1);

            ApplicationHasCategory activeApplicationCategory =
                new ApplicationHasCategory(target, seedCategory1);
            ApplicationHasCategory inactiveApplicationCategory =
                new ApplicationHasCategory(target, seedCategory2);
            inactiveApplicationCategory.setDeletedAt(Instant.now());
            entityManager.persist(activeApplicationCategory);
            entityManager.persist(inactiveApplicationCategory);
            entityManager.flush();

            List<Category> categories = applicationService.getAllCategories(target);
            assertEquals(2, categories.size());
            assertTrue(categories.contains(seedCategory1));
            assertTrue(categories.contains(seedCategory2));
        }

        @Test
        @DisplayName("should return categories even when the category is soft-deleted")
        void shouldReturnCategoriesFromSoftDeletedCategory() {
            Application target = seedApplications.get(0);
            Category deletedCategory = seedCategories.get(1);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, deletedCategory);

            deletedCategory.setDeletedAt(Instant.now());
            entityManager.persist(deletedCategory);
            entityManager.persist(applicationCategory);
            entityManager.flush();

            List<Category> categories = applicationService.getAllCategories(target);
            assertEquals(List.of(deletedCategory), categories);
        }
    }

    @Nested
    class AddCategoryTests {

        @Test
        @DisplayName("should associate category with application")
        void shouldAddCategoryToApplication() {
            Application target = seedApplications.get(0);
            Category seedCategory = seedCategories.get(0);
            applicationService.addCategory(target, seedCategory);

            Optional<ApplicationHasCategory> applicationCategory = applicationCategoryRepository
                .findByApplicationAndCategory(target, seedCategory);
            assertTrue(applicationCategory.isPresent());
            assertEquals(seedCategory, applicationCategory.get().getCategory());
        }

        @Test
        @DisplayName("should fail to add an already active application-category relationship")
        void shouldRejectAlreadyActiveCategoryRelationship() {
            Application target = seedApplications.get(0);
            Category seedCategory = seedCategories.get(0);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, seedCategory);
            entityManager.persist(applicationCategory);
            entityManager.flush();

            assertThrows(DuplicateApplicationCategoryException.class,
                () -> applicationService.addCategory(target, seedCategory));

            assertTrue(applicationCategoryRepository.existsById(applicationCategory.getId()));
            assertNull(
                applicationCategoryRepository.findById(applicationCategory.getId()).get().getDeletedAt());
        }

        @Test
        @DisplayName("should fail to add an inactive category")
        void shouldRejectInactiveCategory() {
            Application target = seedApplications.get(0);
            Category inactiveCategory = seedCategories.get(1);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, inactiveCategory);
            inactiveCategory.setDeletedAt(Instant.now());
            entityManager.persist(applicationCategory);
            entityManager.flush();

            assertThrows(InactiveCategoryException.class,
                () -> applicationService.addCategory(target, inactiveCategory));
        }

        @Test
        @DisplayName("should reactivate a soft-deleted application-category relationship")
        void shouldReactivateSoftDeletedCategoryRelationship() {
            Application target = seedApplications.get(0);
            Category seedCategory = seedCategories.get(0);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, seedCategory);
            applicationCategory.setDeletedAt(Instant.now());
            entityManager.persist(applicationCategory);
            entityManager.flush();

            applicationService.addCategory(target, seedCategory);

            assertNull(
                applicationCategoryRepository.findById(applicationCategory.getId()).get().getDeletedAt());
        }
    }

    @Nested
    class RemoveCategoryTests {

        @Test
        @DisplayName("should remove category from application")
        void shouldRemoveCategoryFromApplication() {
            Application target = seedApplications.get(0);
            Category seedCategory = seedCategories.get(0);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, seedCategory);
            entityManager.persist(applicationCategory);
            entityManager.flush();

            applicationService.removeCategory(target, seedCategory);

            assertTrue(applicationCategoryRepository.existsById(applicationCategory.getId()));
            assertNotNull(applicationCategoryRepository.findById(applicationCategory.getId()).get().getDeletedAt());
        }

        @Test
        @DisplayName("should fail to soft-delete an already soft-deleted application-category relationship")
        void shouldRejectAlreadySoftDeletedCategoryRelationship() {
            Application target = seedApplications.get(0);
            Category seedCategory = seedCategories.get(0);
            ApplicationHasCategory applicationCategory =
                new ApplicationHasCategory(target, seedCategory);
            applicationCategory.setDeletedAt(Instant.now());
            entityManager.persist(applicationCategory);
            entityManager.flush();

            Instant deletedAt = applicationCategory.getDeletedAt();

            assertThrows(InactiveApplicationCategoryException.class,
                () -> applicationService.removeCategory(target, seedCategory));

            assertEquals(deletedAt,
                applicationCategoryRepository.findById(applicationCategory.getId()).get().getDeletedAt());
        }
    }

    @Nested
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    class UpdateCategoriesTests {

        @Test
        @DisplayName("should add and remove categories")
        void shouldAddAndRemoveCategories() {
            Application target = seedApplications.get(0);
            applicationService.addCategory(target, seedCategories.get(0));

            applicationService.updateCategories(target, List.of(seedCategories.get(1)), List.of(seedCategories.get(0)));

            assertEquals(List.of(seedCategories.get(1).getId()), getActiveCategoryIds(target));
        }

        @Test
        @DisplayName("should apply no changes if a removed category was never added")
        void shouldRollBackIfRemovedCategoryWasNeverAdded() {
            Application target = seedApplications.get(0);

            assertThrows(InactiveApplicationCategoryException.class, () -> applicationService.updateCategories(
                target, List.of(seedCategories.get(0)), List.of(seedCategories.get(1))));

            assertEquals(List.of(), getActiveCategoryIds(target));
        }

        private List<UUID> getActiveCategoryIds(Application target) {
            return applicationService.getActiveCategories(target).stream().map(Category::getId).toList();
        }
    }

    @Nested
    class SetApplicationsTrackedTests {

        @Test
        @DisplayName("should update the tracked state of every application")
        void shouldUpdateEveryApplication() {
            applicationService.setApplicationsTracked(Map.of(seedApplications.get(0), false, seedApplications.get(2), true));

            assertFalse(applicationRepository.findById(seedApplications.get(0).getId()).orElseThrow().getTracked());
            assertTrue(applicationRepository.findById(seedApplications.get(2).getId()).orElseThrow().getTracked());
        }
    }

    @Nested
    class SetApplicationTrackedTests {

        @Test
        @DisplayName("should update application tracked state")
        void shouldUpdateApplicationTrackedState() {
            Application target = seedApplications.get(2);

            applicationService.setApplicationTracked(target, true);

            assertTrue(applicationRepository.findById(target.getId()).get().getTracked());
        }
    }

    @Nested
    class FindByIdTests {

        @Test
        @DisplayName("should return application with matching id")
        void shouldReturnApplicationWithMatchingId() {
            Application target = seedApplications.get(1);

            assertEquals(Optional.of(target), applicationService.findById(target.getId()));
        }

        @Test
        @DisplayName("should return empty optional when no application has the id")
        void shouldReturnEmptyWhenIdDoesNotExist() {
            assertEquals(Optional.empty(), applicationService.findById(UUID.randomUUID()));
        }
    }
}
