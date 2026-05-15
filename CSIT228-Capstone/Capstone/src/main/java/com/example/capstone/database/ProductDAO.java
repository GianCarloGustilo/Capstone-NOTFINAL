package com.example.capstone.database;

import com.example.capstone.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO implements GenericDAO<Product> {

    private Connection getConnection() {
        return DBConnection.getInstance().getConnection();
    }

    @Override
    public boolean add(Product product) {
        SchemaHelper.ensureAppSchema();

        String sql = "INSERT INTO products (company_id, category_id, supplier_id, name, description, quantity, price, low_stock_threshold) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            setForeignKeys(statement, product, 2);
            statement.setString(4, product.getName());
            statement.setString(5, product.getDescription());
            statement.setInt(6, product.getQuantity());
            statement.setDouble(7, product.getPrice());
            statement.setInt(8, product.getLowStockThreshold());
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error adding product: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean update(Product product) {
        SchemaHelper.ensureAppSchema();

        String sql = "UPDATE products SET category_id = ?, supplier_id = ?, name = ?, description = ?, quantity = ?, price = ?, low_stock_threshold = ? "
                + "WHERE product_id = ? AND company_id = ?";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            setForeignKeys(statement, product, 1);
            statement.setString(3, product.getName());
            statement.setString(4, product.getDescription());
            statement.setInt(5, product.getQuantity());
            statement.setDouble(6, product.getPrice());
            statement.setInt(7, product.getLowStockThreshold());
            statement.setInt(8, product.getProductId());
            statement.setInt(9, SchemaHelper.getCurrentCompanyId());
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error updating product: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean delete(int id) {
        SchemaHelper.ensureAppSchema();

        String sql = "DELETE FROM products WHERE product_id = ? AND company_id = ?";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, id);
            statement.setInt(2, SchemaHelper.getCurrentCompanyId());
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println("Error deleting product: " + e.getMessage());
            return false;
        }
    }

    @Override
    public List<Product> getAll() {
        List<Product> products = new ArrayList<>();
        SchemaHelper.ensureAppSchema();
        String sql = getBaseSelect() + " WHERE p.company_id = ? ORDER BY p.name";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                products.add(readProduct(resultSet));
            }
        } catch (Exception e) {
            System.out.println("Error loading products: " + e.getMessage());
        }

        return products;
    }

    @Override
    public Product getById(int id) {
        SchemaHelper.ensureAppSchema();

        String sql = getBaseSelect() + " WHERE p.product_id = ? AND p.company_id = ?";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, id);
            statement.setInt(2, SchemaHelper.getCurrentCompanyId());
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                return readProduct(resultSet);
            }
        } catch (Exception e) {
            System.out.println("Error finding product: " + e.getMessage());
        }

        return null;
    }

    public List<Product> search(String keyword) {
        List<Product> products = new ArrayList<>();
        SchemaHelper.ensureAppSchema();
        String sql = getBaseSelect() + " WHERE p.company_id = ? AND (p.name LIKE ? OR p.description LIKE ?) ORDER BY p.name";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            String searchValue = "%" + keyword + "%";
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            statement.setString(2, searchValue);
            statement.setString(3, searchValue);
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                products.add(readProduct(resultSet));
            }
        } catch (Exception e) {
            System.out.println("Error searching products: " + e.getMessage());
        }

        return products;
    }

    public List<Product> searchWithFilters(String keyword, Integer categoryId, String stockFilter) {
        List<Product> products = new ArrayList<>();
        SchemaHelper.ensureAppSchema();
        String sql = getBaseSelect()
                + " WHERE p.company_id = ? AND (p.name LIKE ? OR p.description LIKE ? OR c.name LIKE ? OR s.name LIKE ?) ";

        if (categoryId != null && categoryId > 0) {
            sql += "AND p.category_id = ? ";
        }

        if ("LOW".equalsIgnoreCase(stockFilter)) {
            sql += "AND p.quantity <= p.low_stock_threshold ";
        } else if ("AVAILABLE".equalsIgnoreCase(stockFilter)) {
            sql += "AND p.quantity > 0 ";
        } else if ("OUT".equalsIgnoreCase(stockFilter)) {
            sql += "AND p.quantity = 0 ";
        }

        sql += "ORDER BY p.name";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            String searchValue = "%" + keyword + "%";
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            statement.setString(2, searchValue);
            statement.setString(3, searchValue);
            statement.setString(4, searchValue);
            statement.setString(5, searchValue);

            if (categoryId != null && categoryId > 0) {
                statement.setInt(6, categoryId);
            }

            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                products.add(readProduct(resultSet));
            }
        } catch (Exception e) {
            System.out.println("Error filtering products: " + e.getMessage());
        }

        return products;
    }

    public List<Product> getLowStock() {
        List<Product> products = new ArrayList<>();
        SchemaHelper.ensureAppSchema();
        String sql = getBaseSelect() + " WHERE p.company_id = ? AND p.quantity <= p.low_stock_threshold ORDER BY p.quantity";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            ResultSet resultSet = statement.executeQuery();

            while (resultSet.next()) {
                products.add(readProduct(resultSet));
            }
        } catch (Exception e) {
            System.out.println("Error loading low stock products: " + e.getMessage());
        }

        return products;
    }

    public synchronized boolean adjustStock(int productId, int changeAmount, String note, Integer userId) {
        SchemaHelper.ensureAppSchema();

        Product product = getById(productId);

        if (product == null) {
            return false;
        }

        int oldQuantity = product.getQuantity();
        int newQuantity = oldQuantity + changeAmount;

        if (newQuantity < 0) {
            return false;
        }

        String updateSql = "UPDATE products SET quantity = ? WHERE product_id = ? AND company_id = ?";
        String logSql = "INSERT INTO inventory_logs (product_id, user_id, change_type, quantity_before, quantity_change, quantity_after, note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try {
            PreparedStatement updateStatement = getConnection().prepareStatement(updateSql);
            updateStatement.setInt(1, newQuantity);
            updateStatement.setInt(2, productId);
            updateStatement.setInt(3, SchemaHelper.getCurrentCompanyId());
            updateStatement.executeUpdate();

            PreparedStatement logStatement = getConnection().prepareStatement(logSql);
            logStatement.setInt(1, productId);

            if (userId == null) {
                logStatement.setNull(2, Types.INTEGER);
            } else {
                logStatement.setInt(2, userId);
            }

            if (changeAmount >= 0) {
                logStatement.setString(3, "add");
            } else {
                logStatement.setString(3, "remove");
            }

            logStatement.setInt(4, oldQuantity);
            logStatement.setInt(5, changeAmount);
            logStatement.setInt(6, newQuantity);
            logStatement.setString(7, note);
            logStatement.executeUpdate();

            return true;
        } catch (Exception e) {
            System.out.println("Error updating stock: " + e.getMessage());
            return false;
        }
    }

    public int[] getSummary() {
        SchemaHelper.ensureAppSchema();

        int[] summary = new int[2];
        String sql = "SELECT COUNT(*) AS total_skus, SUM(quantity <= low_stock_threshold) AS low_stock_count FROM products WHERE company_id = ?";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                summary[0] = resultSet.getInt("total_skus");
                summary[1] = resultSet.getInt("low_stock_count");
            }
        } catch (Exception e) {
            System.out.println("Error loading summary: " + e.getMessage());
        }

        return summary;
    }

    public double getTotalValue() {
        SchemaHelper.ensureAppSchema();

        String sql = "SELECT SUM(quantity * price) AS total_value FROM products WHERE company_id = ?";

        try {
            PreparedStatement statement = getConnection().prepareStatement(sql);
            statement.setInt(1, SchemaHelper.getCurrentCompanyId());
            ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                return resultSet.getDouble("total_value");
            }
        } catch (Exception e) {
            System.out.println("Error computing total value: " + e.getMessage());
        }

        return 0;
    }

    private String getBaseSelect() {
        return "SELECT p.*, "
                + "c.name AS category_name, "
                + "s.name AS supplier_name "
                + "FROM products p "
                + "LEFT JOIN categories c ON p.category_id = c.category_id "
                + "LEFT JOIN suppliers s ON p.supplier_id = s.supplier_id";
    }

    private Product readProduct(ResultSet resultSet) throws Exception {
        Product product = new Product();
        product.setProductId(resultSet.getInt("product_id"));
        product.setCompanyId(resultSet.getInt("company_id"));
        product.setCategoryId(resultSet.getInt("category_id"));
        product.setSupplierId(resultSet.getInt("supplier_id"));
        product.setName(resultSet.getString("name"));
        product.setDescription(resultSet.getString("description"));
        product.setQuantity(resultSet.getInt("quantity"));
        product.setPrice(resultSet.getDouble("price"));
        product.setLowStockThreshold(resultSet.getInt("low_stock_threshold"));
        product.setCategoryName(resultSet.getString("category_name"));
        product.setSupplierName(resultSet.getString("supplier_name"));
        return product;
    }

    private void setForeignKeys(PreparedStatement statement, Product product, int startIndex) throws Exception {
        if (product.getCategoryId() > 0) {
            statement.setInt(startIndex, product.getCategoryId());
        } else {
            statement.setNull(startIndex, Types.INTEGER);
        }

        if (product.getSupplierId() > 0) {
            statement.setInt(startIndex + 1, product.getSupplierId());
        } else {
            statement.setNull(startIndex + 1, Types.INTEGER);
        }
    }

}
