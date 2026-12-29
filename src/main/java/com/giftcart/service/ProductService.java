package com.giftcart.service;

import com.giftcart.dto.ProductForm;
import com.giftcart.model.Category;
import com.giftcart.model.Product;
import com.giftcart.repository.CategoryRepository;
import com.giftcart.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    public List<Product> searchProducts(String keyword, Long categoryId, String sortBy) {
        String cleanKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        List<Product> results = productRepository.searchProducts(cleanKeyword, categoryId);
        if ("price_asc".equals(sortBy)) {
            results.sort(Comparator.comparing(Product::getPrice));
        } else if ("price_desc".equals(sortBy)) {
            results.sort(Comparator.comparing(Product::getPrice).reversed());
        } else if ("name".equals(sortBy)) {
            results.sort(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        }
        return results;
    }

    public List<Product> getFeaturedProducts(int limit) {
        List<Product> all = productRepository.findByActiveTrueOrderByCreatedAtDesc();
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + id));
    }

    public List<Product> getAllProductsForAdmin() {
        return productRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Product saveProduct(ProductForm form) {
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Selected category not found."));

        Product product = (form.getId() != null)
                ? productRepository.findById(form.getId()).orElse(new Product())
                : new Product();

        product.setName(form.getName().trim());
        product.setDescription(form.getDescription().trim());
        product.setPrice(form.getPrice());
        product.setStockQuantity(form.getStockQuantity());
        product.setBrand(form.getBrand() != null ? form.getBrand().trim() : null);
        product.setCategory(category);
        product.setActive(form.isActive());

        String img = form.getImageUrl();
        if (img == null || img.trim().isEmpty()) {
            img = "/images/products/default-product.svg";
        }
        product.setImageUrl(img.trim());

        return productRepository.save(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        product.setActive(false);
        productRepository.save(product);
    }
}
