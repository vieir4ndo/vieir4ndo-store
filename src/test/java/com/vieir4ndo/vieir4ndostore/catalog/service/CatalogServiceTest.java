package com.vieir4ndo.vieir4ndostore.catalog.service;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Category;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.dto.ProductRequest;
import com.vieir4ndo.vieir4ndostore.catalog.dto.ProductResponse;
import com.vieir4ndo.vieir4ndostore.catalog.repository.CategoryRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.ProductRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CatalogService catalogService;

    private Product product;
    private Stock stock;
    private Category category;

    @BeforeEach
    void setUp() {
        category = Category.builder().name("Electronics").description("Gadgets").build();
        category.setId(1L);

        product = Product.builder()
                .sku("SKU-1")
                .name("Widget")
                .description("A widget")
                .price(BigDecimal.TEN)
                .category(category)
                .active(true)
                .build();
        product.setId(10L);

        stock = Stock.builder().product(product).quantity(5).build();
    }

    @Test
    void searchMapsPagedResults() {
        Pageable pageable = Pageable.ofSize(10);
        when(productRepository.search(eq("widget"), eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(product), pageable, 1));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        Page<ProductResponse> result = catalogService.search("widget", 1L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).sku()).isEqualTo("SKU-1");
        assertThat(result.getContent().get(0).stockQuantity()).isEqualTo(5);
    }

    @Test
    void findByIdReturnsProductWithStock() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        ProductResponse response = catalogService.findById(10L);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.stockQuantity()).isEqualTo(5);
        assertThat(response.category().name()).isEqualTo("Electronics");
    }

    @Test
    void findByIdThrowsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createPersistsProductAndInitialStock() {
        ProductRequest request = new ProductRequest("SKU-2", "Gadget", "desc", BigDecimal.valueOf(20), 1L, 15);
        when(productRepository.existsBySku("SKU-2")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(20L);
            return p;
        });
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = catalogService.create(request);

        assertThat(response.id()).isEqualTo(20L);
        assertThat(response.sku()).isEqualTo("SKU-2");
        assertThat(response.stockQuantity()).isEqualTo(15);
        assertThat(response.category().id()).isEqualTo(1L);
    }

    @Test
    void createWithoutCategoryAndDefaultsStockToZero() {
        ProductRequest request = new ProductRequest("SKU-3", "NoCategory", null, BigDecimal.ONE, null, null);
        when(productRepository.existsBySku("SKU-3")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(30L);
            return p;
        });
        when(stockRepository.save(any(Stock.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = catalogService.create(request);

        assertThat(response.category()).isNull();
        assertThat(response.stockQuantity()).isZero();
        verify(categoryRepository, never()).findById(any());
    }

    @Test
    void createThrowsWhenSkuAlreadyExists() {
        ProductRequest request = new ProductRequest("SKU-1", "Widget", "desc", BigDecimal.TEN, null, 0);
        when(productRepository.existsBySku("SKU-1")).thenReturn(true);

        assertThatThrownBy(() -> catalogService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("SKU already exists");

        verify(productRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenCategoryNotFound() {
        ProductRequest request = new ProductRequest("SKU-2", "Gadget", "desc", BigDecimal.TEN, 99L, 0);
        when(productRepository.existsBySku("SKU-2")).thenReturn(false);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateModifiesExistingProduct() {
        ProductRequest request = new ProductRequest("SKU-1", "Updated Name", "Updated desc", BigDecimal.valueOf(99), 1L, null);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        ProductResponse response = catalogService.update(10L, request);

        assertThat(response.name()).isEqualTo("Updated Name");
        assertThat(response.description()).isEqualTo("Updated desc");
        assertThat(response.price()).isEqualByComparingTo(BigDecimal.valueOf(99));
    }

    @Test
    void deactivateMarksProductAsInactive() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        catalogService.deactivate(10L);

        assertThat(product.isActive()).isFalse();
    }

    @Test
    void deactivateThrowsWhenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.deactivate(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void adjustStockIncreasesQuantityForPositiveDelta() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        ProductResponse response = catalogService.adjustStock(10L, 10);

        assertThat(response.stockQuantity()).isEqualTo(15);
    }

    @Test
    void adjustStockDecreasesQuantityForNegativeDelta() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        ProductResponse response = catalogService.adjustStock(10L, -3);

        assertThat(response.stockQuantity()).isEqualTo(2);
    }

    @Test
    void adjustStockThrowsWhenDecreasingBelowZero() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.of(stock));

        assertThatThrownBy(() -> catalogService.adjustStock(10L, -100))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void adjustStockThrowsWhenStockRecordMissing() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(stockRepository.findByProductId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.adjustStock(10L, 5))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

