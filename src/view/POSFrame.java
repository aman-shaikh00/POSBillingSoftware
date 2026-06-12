package view;
import database.DBConnection;
import model.Product;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;

public class POSFrame extends JFrame {
    // Product Management Components
    private JTextField txtProdName, txtProdPrice, txtProdStock;
    private JComboBox<Product> comboBillingProducts;

    // Billing Components
    private JTextField txtBillingQty;
    private JTable cartTable;
    private DefaultTableModel cartModel;
    private JLabel lblTotal;

    private double grandTotal = 0.0;
    private ArrayList<CartItem> cartItems = new ArrayList<>();

    public POSFrame() {
        setTitle("POS Billing Software");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Product Management", createProductPanel());
        tabbedPane.addTab("Invoice Generation", createBillingPanel());

        add(tabbedPane);
        loadProductComboBox();
    }

    private JPanel createProductPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        formPanel.add(new JLabel("Product Name:"));
        txtProdName = new JTextField();
        formPanel.add(txtProdName);

        formPanel.add(new JLabel("Price ($):"));
        txtProdPrice = new JTextField();
        formPanel.add(txtProdPrice);

        formPanel.add(new JLabel("Stock Quantity:"));
        txtProdStock = new JTextField();
        formPanel.add(txtProdStock);

        JButton btnAddProduct = new JButton("Save Product");
        formPanel.add(btnAddProduct);

        panel.add(formPanel, BorderLayout.NORTH);

        btnAddProduct.addActionListener(e -> saveProduct());
        return panel;
    }

    private JPanel createBillingPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Selection Bar
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        comboBillingProducts = new JComboBox<>();
        txtBillingQty = new JTextField(5);
        JButton btnAddToCart = new JButton("Add to Cart");

        topPanel.add(new JLabel("Select Product:"));
        topPanel.add(comboBillingProducts);
        topPanel.add(new JLabel("Qty:"));
        topPanel.add(txtBillingQty);
        topPanel.add(btnAddToCart);

        panel.add(topPanel, BorderLayout.NORTH);

        // Cart Table
        String[] columns = {"ID", "Product Name", "Price", "Qty", "Subtotal"};
        cartModel = new DefaultTableModel(columns, 0);
        cartTable = new JTable(cartModel);
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        // Checkout Bar
        JPanel bottomPanel = new JPanel(new BorderLayout());
        lblTotal = new JLabel("Grand Total: $0.00");
        lblTotal.setFont(new Font("Arial", Font.BOLD, 16));
        JButton btnCheckout = new JButton("Generate & Save Invoice");

        bottomPanel.add(lblTotal, BorderLayout.WEST);
        bottomPanel.add(btnCheckout, BorderLayout.EAST);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        btnAddToCart.addActionListener(e -> addToCart());
        btnCheckout.addActionListener(e -> checkout());

        return panel;
    }

    private void saveProduct() {
        String name = txtProdName.getText().trim();
        String priceStr = txtProdPrice.getText().trim();
        String stockStr = txtProdStock.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required!");
            return;
        }

        String sql = "INSERT INTO products (name, price, stock) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            pstmt.setDouble(2, Double.parseDouble(priceStr));
            pstmt.setInt(3, Integer.parseInt(stockStr));
            pstmt.executeUpdate();

            JOptionPane.showMessageDialog(this, "Product added successfully!");
            txtProdName.setText("");
            txtProdPrice.setText("");
            txtProdStock.setText("");
            loadProductComboBox();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving product: " + ex.getMessage());
        }
    }

    private void loadProductComboBox() {
        comboBillingProducts.removeAllItems();
        String sql = "SELECT * FROM products ORDER BY name ASC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Product p = new Product(
                        rs.getInt("product_id"),
                        rs.getString("name"),
                        rs.getDouble("price"),
                        rs.getInt("stock")
                );
                comboBillingProducts.addItem(p);
            }
        } catch (Exception ex) {
            System.out.println("Error loading products: " + ex.getMessage());
        }
    }

    private void addToCart() {
        Product selected = (Product) comboBillingProducts.getSelectedItem();
        String qtyStr = txtBillingQty.getText().trim();

        if (selected == null || qtyStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a item and enter quantity!");
            return;
        }

        try {
            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) throw new NumberFormatException();

            double subtotal = selected.getPrice() * qty;
            cartItems.add(new CartItem(selected, qty, subtotal));

            cartModel.addRow(new Object[]{
                    selected.getId(), selected.getName(), selected.getPrice(), qty, subtotal
            });

            grandTotal += subtotal;
            lblTotal.setText(String.format("Grand Total: $%.2f", grandTotal));
            txtBillingQty.setText("");

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid valid positive quantity.");
        }
    }

    private void checkout() {
        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart is empty!");
            return;
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            // 1. Insert Invoice Record
            String invoiceSql = "INSERT INTO invoices (total_amount) VALUES (?)";
            PreparedStatement invoiceStmt = conn.prepareStatement(invoiceSql, Statement.RETURN_GENERATED_KEYS);
            invoiceStmt.setDouble(1, grandTotal);
            invoiceStmt.executeUpdate();

            ResultSet generatedKeys = invoiceStmt.getGeneratedKeys();
            int invoiceId = -1;
            if (generatedKeys.next()) {
                invoiceId = generatedKeys.getInt(1);
            }

            // 2. Insert Items & Update Stock
            String itemSql = "INSERT INTO invoice_items (invoice_id, product_id, quantity, subtotal) VALUES (?, ?, ?, ?)";
            String stockSql = "UPDATE products SET stock = stock - ? WHERE product_id = ?";

            PreparedStatement itemStmt = conn.prepareStatement(itemSql);
            PreparedStatement stockStmt = conn.prepareStatement(stockSql);

            for (CartItem item : cartItems) {
                // Save item
                itemStmt.setInt(1, invoiceId);
                itemStmt.setInt(2, item.product.getId());
                itemStmt.setInt(3, item.qty);
                itemStmt.setDouble(4, item.subtotal);
                itemStmt.addBatch();

                // Deduct stock
                stockStmt.setInt(1, item.qty);
                stockStmt.setInt(2, item.product.getId());
                stockStmt.addBatch();
            }

            itemStmt.executeBatch();
            stockStmt.executeBatch();

            conn.commit(); // Commit transaction
            JOptionPane.showMessageDialog(this, "Invoice #" + invoiceId + " saved successfully!");

            // Reset fields
            cartModel.setRowCount(0);
            cartItems.clear();
            grandTotal = 0.0;
            lblTotal.setText("Grand Total: $0.00");
            loadProductComboBox();

        } catch (Exception ex) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException e) { e.printStackTrace(); }
            }
            JOptionPane.showMessageDialog(this, "Transaction failed: " + ex.getMessage());
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
    }

    // Inner class helper for cart processing
    private static class CartItem {
        Product product;
        int qty;
        double subtotal;

        CartItem(Product product, int qty, double subtotal) {
            this.product = product;
            this.qty = qty;
            this.subtotal = subtotal;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new POSFrame().setVisible(true));
    }
}
