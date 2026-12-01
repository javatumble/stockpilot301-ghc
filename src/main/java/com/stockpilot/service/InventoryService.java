package com.stockpilot.service;

import com.stockpilot.model.Category;
import com.stockpilot.model.Product;
import com.stockpilot.model.StockMovement;
import com.stockpilot.repository.InventoryRepository;
import com.stockpilot.web.UpdateCategoryRequest;
import com.stockpilot.web.UpdateProductRequest;
import com.stockpilot.web.CreateStockMovementRequest;
import com.stockpilot.web.CreateProductRequest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class InventoryService {
    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    public List<Product> findProducts() {
        return findProducts(null, false);
    }

    public List<Product> findProducts(Long categoryId, boolean lowStockOnly) {
        if (categoryId != null && categoryId < 1) {
            throw new ProductFieldException("categoryId", "Select a valid category.", HttpStatus.BAD_REQUEST);
        }
        return inventoryRepository.findProducts(categoryId, lowStockOnly);
    }

    public Product createProduct(CreateProductRequest request) {
        if (!inventoryRepository.categoryExists(request.categoryId())) {
            throw new ProductFieldException("categoryId", "Select an existing category.", HttpStatus.BAD_REQUEST);
        }
        if (inventoryRepository.existsBySku(request.sku())) {
            throw duplicateSku();
        }
        try {
            return inventoryRepository.insertProduct(request.categoryId(), request.sku(),
                    request.name(), request.reorderLevel(), request.unitPrice());
        } catch (DuplicateKeyException exception) {
            throw duplicateSku();
        }
    }

    private ProductFieldException duplicateSku() {
        return new ProductFieldException("sku", "This SKU is already in use.", HttpStatus.CONFLICT);
    }

    public Product updateProduct(Long productId, UpdateProductRequest request) {
        requireProduct(productId);
        if (!inventoryRepository.categoryExists(request.categoryId())) {
            throw new ProductFieldException("categoryId", "Select an existing category.", HttpStatus.BAD_REQUEST);
        }
        if (inventoryRepository.existsBySkuExceptId(request.sku(), productId)) {
            throw duplicateSku();
        }
        try {
            return inventoryRepository.updateProduct(productId, request.categoryId(), request.sku(),
                    request.name(), request.reorderLevel(), request.unitPrice(), request.active());
        } catch (DuplicateKeyException exception) {
            throw duplicateSku();
        }
    }

    @Transactional
    public void deleteProduct(Long productId) {
        requireProduct(productId);
        inventoryRepository.deleteProduct(productId);
    }

    public Category updateCategory(Long categoryId, UpdateCategoryRequest request) {
        requireCategory(categoryId);
        if (inventoryRepository.categoryNameExistsExceptId(request.name(), categoryId)) {
            throw new ProductFieldException("name", "This category name is already in use.", HttpStatus.CONFLICT);
        }
        try {
            return inventoryRepository.updateCategory(categoryId, request.name(), request.description());
        } catch (DuplicateKeyException exception) {
            throw new ProductFieldException("name", "This category name is already in use.", HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        requireCategory(categoryId);
        if (inventoryRepository.categoryHasProducts(categoryId)) {
            throw categoryInUse();
        }
        try {
            inventoryRepository.deleteCategory(categoryId);
        } catch (DataIntegrityViolationException exception) {
            throw categoryInUse();
        }
    }

    private void requireProduct(Long productId) {
        if (!inventoryRepository.productExists(productId)) {
            throw new ProductFieldException("productId", "Product was not found.", HttpStatus.NOT_FOUND);
        }
    }

    private void requireCategory(Long categoryId) {
        if (!inventoryRepository.categoryExists(categoryId)) {
            throw new ProductFieldException("categoryId", "Category was not found.", HttpStatus.NOT_FOUND);
        }
    }

    private ProductFieldException categoryInUse() {
        return new ProductFieldException("categoryId",
                "Cannot delete a category while products are assigned to it.", HttpStatus.CONFLICT);
    }

    public List<Category> findCategories() {
        return inventoryRepository.findCategories();
    }

    public List<StockMovement> findMovements() {
        return findMovements(null);
    }

    public List<StockMovement> findMovements(String movementType) {
        validateMovementType(movementType);
        return inventoryRepository.findMovements(movementType, null);
    }

    public List<StockMovement> findProductMovements(Long productId, String movementType) {
        validateMovementType(movementType);
        if (!inventoryRepository.productExists(productId)) {
            throw new ProductFieldException("productId", "Product was not found.", HttpStatus.NOT_FOUND);
        }
        return inventoryRepository.findMovements(movementType, productId);
    }

    @Transactional
    public StockMovement recordMovement(Long productId, CreateStockMovementRequest request) {
        if (!inventoryRepository.productExists(productId)) {
            throw new ProductFieldException("productId", "Product was not found.", HttpStatus.NOT_FOUND);
        }
        StockMovement movement = inventoryRepository.recordMovement(productId,
                request.movementType(), request.quantity(), request.note());
        if (movement == null) {
            throw new ProductFieldException("quantity", "OUT quantity exceeds the available stock.", HttpStatus.CONFLICT);
        }
        return movement;
    }

    private void validateMovementType(String movementType) {
        if (movementType != null && !Set.of("IN", "OUT", "ADJUST").contains(movementType)) {
            throw new ProductFieldException("movementType", "Choose IN, OUT, or ADJUST.", HttpStatus.BAD_REQUEST);
        }
    }
}