package com.codingonapotato.illuminactivity.category;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import java.time.Instant;
import java.util.List;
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
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategoryRepository;
import com.codingonapotato.illuminactivity.application.ApplicationRepository;
import com.codingonapotato.illuminactivity.category.exception.DuplicateCategoryException;

@DataJpaTest 
@Import(CategoryServiceImpl.class)
public class CategoryServiceImplTests {

    @Autowired 
    private CategoryService categoryService;

    @Autowired
    private CategoryRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ApplicationHasCategoryRepository applicationCategoryRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    private List<Category> seedCategories = List.of(
        new Category("productivity", "#eb4034"),
        new Category("entertainment", "#eb4034"),
        new Category("wedding planning", "#eb4034") 
    );

    @BeforeEach 
    void setup() {
        seedCategories.forEach(entityManager::persist);
    }

    @AfterEach 
    void teardown() {
        applicationCategoryRepository.deleteAll();
        repository.deleteAll();
        applicationRepository.deleteAll();
    }

    @Nested
    class GetCategoriesTests {
        @Test
        @DisplayName("should return active categories")
        void shouldReturnActiveCategories() {
            Category inactiveCategory = seedCategories.get(2);
            inactiveCategory.setDeletedAt(Instant.now());
            entityManager.flush();

            List<Category> categories = categoryService.getCategories();

            assertEquals(seedCategories.size() - 1, categories.size());
            assertFalse(categories.contains(inactiveCategory));
        }
    }

    @Nested
    class CategoryNameExistsTests {
        @Test
        @DisplayName("should find names of active and soft-deleted categories")
        void shouldFindActiveAndSoftDeletedNames() {
            categoryService.deleteCategory(seedCategories.get(0));

            assertTrue(categoryService.categoryNameExists(seedCategories.get(0).getName()));
            assertTrue(categoryService.categoryNameExists(seedCategories.get(1).getName()));
            assertFalse(categoryService.categoryNameExists("Bing Chilling"));
        }
    }

    @Nested
    class CreateCategoryTests {

        @Test
        @DisplayName("should return the id of the created or reactivated category")
        void shouldReturnId() {
            String name = "Bing Chilling";
            UUID id = categoryService.createCategory(name, "#FFFFFF");
            assertEquals(repository.findByName(name).orElseThrow().getId(), id);

            categoryService.deleteCategory(repository.findById(id).orElseThrow());
            assertEquals(id, categoryService.createCategory(name, "#111111"));
        }
        
        @Test 
        @DisplayName("should create new category")
        void shouldCreateNewCategory() {
            String name = "Bing Chilling";
            String colour =  "#FFFFFF";
            
            try {
                categoryService.createCategory(name, colour);
                assertTrue(repository.existsByName(name));
            } catch (Exception e) {
                fail("Should not have thrown exception");
            }
        }

        @Test 
        @DisplayName("should reject existing category")
        void shouldRejectExistingCategory() {
            String name = "Bing Chilling";
            String colour =  "#FFFFFF";

            try {
                categoryService.createCategory(name, colour);
                categoryService.createCategory(name, colour);
                fail("Should have thrown exception");
            } catch (Exception e) {
                assertTrue(e instanceof DuplicateCategoryException);
            }
        }

        @Test
        @DisplayName("should have category with same name as soft-deleted one with updated colour")
        void shouldReactivateCategoryWithUpdatedColour() {
            Category target = seedCategories.get(0);
            String name = target.getName();
            String newColour = "#111111";

            categoryService.deleteCategory(target);
            categoryService.createCategory(name, newColour);

            Category reactivatedCategory = repository.findByName(name).get();
            assertNull(reactivatedCategory.getDeletedAt());
            assertEquals(newColour, reactivatedCategory.getColour());
        }
    }

    @Nested
    class EditCategoryTests {
        
        @Test 
        @DisplayName("should update category name and colour")
        void shouldUpdateCategory() {
            String newName = "Bing Chilling";
            String newColour =  "#FFFFFF";
            Category target = seedCategories.get(0);
            String targetName = target.getName();

            try {
                categoryService.editCategory(target, newName, newColour);
                assertTrue(repository.existsByName(newName));
                assertFalse(repository.existsByName(targetName));
            } catch (Exception e) {
                fail("Should not have thrown exception");
            }
        }

        @Test
        @DisplayName("should update only category colour")
        void shouldUpdateCategoryColourWithoutChangingName() {
            Category target = seedCategories.get(0);
            String name = target.getName();
            String newColour = "#FFFFFF";

            categoryService.editCategory(target, name, newColour);

            Category updated = repository.findByName(name).orElseThrow();
            assertEquals(name, updated.getName());
            assertEquals(newColour, updated.getColour());
        }

        @Test 
        @DisplayName("should reject update category name to one that already exists")
        void shouldRejectUpdateNameToExistingCategory() {
            Category target = seedCategories.get(0);
            String newName = seedCategories.get(1).getName();
            String newColour =  "#FFFFFF";

            try {
                categoryService.editCategory(target, newName, newColour);
                fail("Should have thrown exception");
            } catch (Exception e) {
                assertTrue(e instanceof DuplicateCategoryException);
            }
        }

        @Test
        @DisplayName("should reactivate soft-deleted category and deactivate the old one")
        void shouldReactivateSoftDeletedCategoryWhenRenaming() {
            Category category1 = seedCategories.get(0);
            Category category2 = seedCategories.get(1);
            List<Application> applications = List.of(
                new Application("C:\\Example\\category-test-1.exe", "Category Test 1", true),
                new Application("C:\\Example\\category-test-2.exe", "Category Test 2", true)
            );

            applications.forEach(application -> {
                entityManager.persist(application);
                entityManager.persist(new ApplicationHasCategory(application, category1));
                entityManager.persist(new ApplicationHasCategory(application, category2));
            });
            entityManager.flush();

            String newColour = "#FFFFFF";
            categoryService.deleteCategory(category1);
            categoryService.editCategory(category2, category1.getName(), newColour);

            entityManager.flush();
            entityManager.clear();

            assertNull(repository.findByName(category1.getName()).get().getDeletedAt());
            assertEquals(repository.findByName(category1.getName()).get().getColour(), newColour);
            assertNotNull(repository.findByName(category2.getName()).get().getDeletedAt());

            applications.forEach(application -> {
                ApplicationHasCategory category1Pair = applicationCategoryRepository.findByApplicationAndCategory(
                    application, category1).get();
                ApplicationHasCategory category2Pair = applicationCategoryRepository.findByApplicationAndCategory(
                    application, category2).get();

                assertNull(category1Pair.getDeletedAt());
                assertNull(category2Pair.getDeletedAt());
            });
        }
    }

    @Nested
    class DeleteCategoryTests {
        
        @Test 
        @DisplayName("should delete category")
        void shouldDeleteCategory() {
            Category target = seedCategories.get(0);
            String targetName = target.getName();

            categoryService.deleteCategory(target);
            assertTrue(repository.existsByName(targetName));
            assertTrue(repository.findByName(targetName).get().getDeletedAt() instanceof Instant);
        }

        @Test
        @DisplayName("should keep the original deletion time when deleting a soft-deleted category")
        void shouldKeepOriginalDeletionTime() {
            Category target = seedCategories.get(0);
            Instant deletedAt = Instant.parse("2026-01-01T00:00:00Z");
            target.setDeletedAt(deletedAt);

            categoryService.deleteCategory(target);

            assertEquals(deletedAt, repository.findById(target.getId()).orElseThrow().getDeletedAt());
        }
    }

    @Nested
    class FindByIdTests {

        @Test
        @DisplayName("should return category with matching id")
        void shouldReturnCategoryWithMatchingId() {
            Category target = seedCategories.get(1);

            assertEquals(Optional.of(target), categoryService.findById(target.getId()));
        }

        @Test
        @DisplayName("should return soft-deleted category with matching id")
        void shouldReturnSoftDeletedCategory() {
            Category target = seedCategories.get(0);
            target.setDeletedAt(Instant.now());
            entityManager.flush();

            assertEquals(Optional.of(target), categoryService.findById(target.getId()));
        }

        @Test
        @DisplayName("should return empty optional when no category has the id")
        void shouldReturnEmptyWhenIdDoesNotExist() {
            assertEquals(Optional.empty(), categoryService.findById(UUID.randomUUID()));
        }
    }
}
