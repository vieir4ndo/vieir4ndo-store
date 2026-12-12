package com.vieir4ndo.vieir4ndostore.catalog.service;

import com.vieir4ndo.vieir4ndostore.catalog.domain.Category;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Product;
import com.vieir4ndo.vieir4ndostore.catalog.domain.Stock;
import com.vieir4ndo.vieir4ndostore.catalog.dto.CategoryResponse;
import com.vieir4ndo.vieir4ndostore.catalog.dto.ProductRequest;
import com.vieir4ndo.vieir4ndostore.catalog.dto.ProductResponse;
import com.vieir4ndo.vieir4ndostore.catalog.repository.CategoryRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.ProductRepository;
import com.vieir4ndo.vieir4ndostore.catalog.repository.StockRepository;
import com.vieir4ndo.vieir4ndostore.common.exception.BusinessException;
import com.vieir4ndo.vieir4ndostore.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private final ProductRepository productRepository;
    private final StockRepository stockRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String name, Long categoryId, Pageable pageable) {
        return productRepository.search(name, categoryId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new BusinessException("SKU already exists: " + request.sku());
        }

        Category category = resolveCategory(request.categoryId());

        Product product = Product.builder()
                .sku(request.sku())
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .category(category)
                .active(true)
                .build();
        product = productRepository.save(product);

        Stock stock = Stock.builder()
                .product(product)
                .quantity(request.initialStock() != null ? request.initialStock() : 0)
                .build();
        stockRepository.save(stock);

        return toResponse(product, stock);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProductOrThrow(id);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCategory(resolveCategory(request.categoryId()));
        return toResponse(product);
    }

    @Transactional
    public void deactivate(Long id) {
        Product product = getProductOrThrow(id);
        product.setActive(false);
    }

    @Transactional
    public ProductResponse adjustStock(Long productId, int delta) {
        Product product = getProductOrThrow(productId);
        Stock stock = stockRepository.findByProductId(productId)
                .orElseThrow(() -> ResourceNotFoundException.of("Stock", productId));
        if (delta >= 0) {
            stock.increase(delta);
        } else {
            stock.decrease(-delta);
        }
        return toResponse(product, stock);
    }

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> ResourceNotFoundException.of("Category", categoryId));
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Product", id));
    }

    private ProductResponse toResponse(Product product) {
        Stock stock = stockRepository.findByProductId(product.getId()).orElse(null);
        return toResponse(product, stock);
    }

    private ProductResponse toResponse(Product product, Stock stock) {
        CategoryResponse categoryResponse = product.getCategory() == null ? null :
                new CategoryResponse(product.getCategory().getId(), product.getCategory().getName(), product.getCategory().getDescription());
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.isActive(),
                stock != null ? stock.getQuantity() : 0,
                categoryResponse
        );
    }
}



