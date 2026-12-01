package com.stockpilot.web;

import com.stockpilot.model.Category;
import com.stockpilot.model.Product;
import com.stockpilot.model.StockMovement;
import com.stockpilot.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import javax.validation.Valid;

@RestController
@RequestMapping("/api")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products")
    public List<Product> products(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean lowStockOnly) {
        return inventoryService.findProducts(categoryId, lowStockOnly);
    }

    @PostMapping("/products")
    public ResponseEntity<Product> createProduct(@Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.createProduct(request));
    }

    @PutMapping("/products/{productId}")
    public Product updateProduct(@PathVariable Long productId,
                                 @Valid @RequestBody UpdateProductRequest request) {
        return inventoryService.updateProduct(productId, request);
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long productId) {
        inventoryService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return inventoryService.findCategories();
    }

    @PutMapping("/categories/{categoryId}")
    public Category updateCategory(@PathVariable Long categoryId,
                                   @Valid @RequestBody UpdateCategoryRequest request) {
        return inventoryService.updateCategory(categoryId, request);
    }

    @DeleteMapping("/categories/{categoryId}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long categoryId) {
        inventoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/movements")
    public List<StockMovement> movements(@RequestParam(required = false) String movementType) {
        return inventoryService.findMovements(movementType);
    }

    @GetMapping("/products/{productId}/movements")
    public List<StockMovement> productMovements(
            @PathVariable Long productId,
            @RequestParam(required = false) String movementType) {
        return inventoryService.findProductMovements(productId, movementType);
    }

    @PostMapping("/products/{productId}/movements")
    public ResponseEntity<StockMovement> recordMovement(
            @PathVariable Long productId,
            @Valid @RequestBody CreateStockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventoryService.recordMovement(productId, request));
    }
}