package com.stockpilot.repository;

import com.stockpilot.model.Category;
import com.stockpilot.model.Product;
import com.stockpilot.model.StockMovement;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.math.BigDecimal;
import java.util.List;

@Repository
public class InventoryRepository {
    private final JdbcTemplate jdbcTemplate;

    public InventoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Product> findProducts(Long categoryId, boolean lowStockOnly) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id, p.category_id, c.name AS category_name, p.sku, p.name,
                       p.quantity_on_hand, p.reorder_level, p.unit_price, p.active
                FROM products p
                JOIN categories c ON c.id = p.category_id
                WHERE 1 = 1
                """);
        List<Object> parameters = new java.util.ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND p.category_id = ?");
            parameters.add(categoryId);
        }
        if (lowStockOnly) {
            sql.append(" AND p.quantity_on_hand <= p.reorder_level");
        }
        sql.append(" ORDER BY p.id");
        return jdbcTemplate.query(sql.toString(), (result, rowNumber) -> new Product(
                result.getLong("id"),
                result.getLong("category_id"),
                result.getString("category_name"),
                result.getString("sku"),
                result.getString("name"),
                result.getInt("quantity_on_hand"),
                result.getInt("reorder_level"),
                result.getBigDecimal("unit_price"),
                result.getBoolean("active")), parameters.toArray());
    }

    public boolean existsBySku(String sku) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE sku = ?", Integer.class, sku);
        return count != null && count > 0;
    }

    public boolean existsBySkuExceptId(String sku, Long productId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE sku = ? AND id <> ?",
                Integer.class, sku, productId);
        return count != null && count > 0;
    }

    public Product updateProduct(Long productId, Long categoryId, String sku, String name,
                                 Integer reorderLevel, BigDecimal unitPrice, Boolean active) {
        jdbcTemplate.update("""
                UPDATE products
                SET category_id = ?, sku = ?, name = ?, reorder_level = ?, unit_price = ?, active = ?
                WHERE id = ?
                """, categoryId, sku, name, reorderLevel, unitPrice, active, productId);
        return findProductById(productId);
    }

    public Product findProductById(Long productId) {
        return jdbcTemplate.queryForObject("""
                SELECT p.id, p.category_id, c.name AS category_name, p.sku, p.name,
                       p.quantity_on_hand, p.reorder_level, p.unit_price, p.active
                FROM products p
                JOIN categories c ON c.id = p.category_id
                WHERE p.id = ?
                """, (result, rowNumber) -> new Product(
                result.getLong("id"),
                result.getLong("category_id"),
                result.getString("category_name"),
                result.getString("sku"),
                result.getString("name"),
                result.getInt("quantity_on_hand"),
                result.getInt("reorder_level"),
                result.getBigDecimal("unit_price"),
                result.getBoolean("active")), productId);
    }

    public void deleteProduct(Long productId) {
        jdbcTemplate.update("DELETE FROM products WHERE id = ?", productId);
    }

    public boolean categoryExists(Long categoryId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories WHERE id = ?", Integer.class, categoryId);
        return count != null && count > 0;
    }

    public boolean categoryNameExistsExceptId(String name, Long categoryId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories WHERE name = ? AND id <> ?",
                Integer.class, name, categoryId);
        return count != null && count > 0;
    }

    public Category updateCategory(Long categoryId, String name, String description) {
        jdbcTemplate.update("UPDATE categories SET name = ?, description = ? WHERE id = ?",
                name, description, categoryId);
        return jdbcTemplate.queryForObject("""
                SELECT id, name, description
                FROM categories
                WHERE id = ?
                """, (result, rowNumber) -> new Category(
                result.getLong("id"), result.getString("name"), result.getString("description")), categoryId);
    }

    public boolean categoryHasProducts(Long categoryId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE category_id = ?", Integer.class, categoryId);
        return count != null && count > 0;
    }

    public void deleteCategory(Long categoryId) {
        jdbcTemplate.update("DELETE FROM categories WHERE id = ?", categoryId);
    }

    public Product insertProduct(Long categoryId, String sku, String name,
                                 Integer reorderLevel, BigDecimal unitPrice) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO products (category_id, sku, name, reorder_level, unit_price)
                    VALUES (?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, categoryId);
            statement.setString(2, sku);
            statement.setString(3, name);
            statement.setInt(4, reorderLevel);
            statement.setBigDecimal(5, unitPrice);
            return statement;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the new product ID.");
        }
        String categoryName = jdbcTemplate.queryForObject(
            "SELECT name FROM categories WHERE id = ?", String.class, categoryId);
        return new Product(generatedId.longValue(), categoryId, categoryName,
            sku, name, 0, reorderLevel, unitPrice, true);
    }

    public List<Category> findCategories() {
        return jdbcTemplate.query("""
                SELECT id, name, description
                FROM categories
                ORDER BY name
                """, (result, rowNumber) -> new Category(
                result.getLong("id"),
                result.getString("name"),
                result.getString("description")));
    }

    public boolean productExists(Long productId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ?", Integer.class, productId);
        return count != null && count > 0;
    }

    public List<StockMovement> findMovements(String movementType, Long productId) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.id, m.product_id, p.name AS product_name, m.movement_type,
                       m.quantity, m.note, m.created_at
                FROM stock_movements m
                JOIN products p ON p.id = m.product_id
                WHERE 1 = 1
                """);
        List<Object> parameters = new java.util.ArrayList<>();
        if (movementType != null) {
            sql.append(" AND m.movement_type = ?");
            parameters.add(movementType);
        }
        if (productId != null) {
            sql.append(" AND m.product_id = ?");
            parameters.add(productId);
        }
        sql.append(" ORDER BY m.created_at DESC, m.id DESC");
        return jdbcTemplate.query(sql.toString(), (result, rowNumber) -> new StockMovement(
                result.getLong("id"),
                result.getLong("product_id"),
                result.getString("product_name"),
                result.getString("movement_type"),
                result.getInt("quantity"),
                result.getString("note"),
                result.getTimestamp("created_at").toLocalDateTime()), parameters.toArray());
    }

    public StockMovement recordMovement(Long productId, String movementType, int quantity, String note) {
        int updatedRows = switch (movementType) {
            case "IN" -> jdbcTemplate.update(
                    "UPDATE products SET quantity_on_hand = quantity_on_hand + ? WHERE id = ?",
                    quantity, productId);
            case "OUT" -> jdbcTemplate.update("""
                    UPDATE products
                    SET quantity_on_hand = quantity_on_hand - ?
                    WHERE id = ? AND quantity_on_hand >= ?
                    """, quantity, productId, quantity);
            case "ADJUST" -> jdbcTemplate.update(
                    "UPDATE products SET quantity_on_hand = ? WHERE id = ?", quantity, productId);
            default -> throw new IllegalArgumentException("Unsupported movement type: " + movementType);
        };
        if (updatedRows == 0) {
            return null;
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO stock_movements (product_id, movement_type, quantity, note)
                    VALUES (?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, productId);
            statement.setString(2, movementType);
            statement.setInt(3, quantity);
            statement.setString(4, note);
            return statement;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the new movement ID.");
        }
        return jdbcTemplate.queryForObject("""
                SELECT m.id, m.product_id, p.name AS product_name, m.movement_type,
                       m.quantity, m.note, m.created_at
                FROM stock_movements m
                JOIN products p ON p.id = m.product_id
                WHERE m.id = ?
                """, (result, rowNumber) -> new StockMovement(
                result.getLong("id"),
                result.getLong("product_id"),
                result.getString("product_name"),
                result.getString("movement_type"),
                result.getInt("quantity"),
                result.getString("note"),
                result.getTimestamp("created_at").toLocalDateTime()), generatedId.longValue());
    }
}