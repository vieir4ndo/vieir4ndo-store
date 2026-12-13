package com.vieir4ndo.vieir4ndostore.catalog.service;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Category;
import com.vieir4ndo.vieir4ndostore.catalog.dto.CategoryRequest;
import com.vieir4ndo.vieir4ndostore.catalog.dto.CategoryResponse;
import com.vieir4ndo.vieir4ndostore.catalog.repository.CategoryRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void findAllMapsAllCategories() {
        Category electronics = Category.builder().name("Electronics").description("Gadgets").build();
        electronics.setId(1L);
        Category books = Category.builder().name("Books").description("Reading").build();
        books.setId(2L);

        when(categoryRepository.findAll()).thenReturn(List.of(electronics, books));

        List<CategoryResponse> result = categoryService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(CategoryResponse::name).containsExactly("Electronics", "Books");
    }

    @Test
    void findByIdReturnsCategory() {
        Category category = Category.builder().name("Electronics").description("Gadgets").build();
        category.setId(1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        CategoryResponse response = categoryService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Electronics");
    }

    @Test
    void findByIdThrowsWhenNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createPersistsNewCategory() {
        CategoryRequest request = new CategoryRequest("Electronics", "Gadgets");
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CategoryResponse response = categoryService.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Electronics");
        assertThat(response.description()).isEqualTo("Gadgets");
    }

    @Test
    void createThrowsWhenCategoryNameAlreadyExists() {
        CategoryRequest request = new CategoryRequest("Electronics", "Gadgets");
        Category existing = Category.builder().name("Electronics").build();
        when(categoryRepository.findByName("Electronics")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void updateModifiesExistingCategory() {
        Category category = Category.builder().name("Old").description("Old desc").build();
        category.setId(1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        CategoryResponse response = categoryService.update(1L, new CategoryRequest("New", "New desc"));

        assertThat(response.name()).isEqualTo("New");
        assertThat(response.description()).isEqualTo("New desc");
    }

    @Test
    void updateThrowsWhenNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());
        CategoryRequest request = new CategoryRequest("New", "desc");

        assertThatThrownBy(() -> categoryService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesExistingCategory() {
        when(categoryRepository.existsById(1L)).thenReturn(true);

        categoryService.delete(1L);

        verify(categoryRepository).deleteById(1L);
    }

    @Test
    void deleteThrowsWhenNotFound() {
        when(categoryRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(categoryRepository, never()).deleteById(any());
    }
}

