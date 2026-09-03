# POS Billing Software

A desktop-based Point of Sale (POS) application built using Java Swing, PostgreSQL, and JDBC. The system allows retail business owners to manage their product catalog inventory, dynamically build client bills via a checkout cart, automatically track stock deductions, and process complete transactions securely.

##  Features

*   **Product Management:** Quickly add new inventory items with pricing metrics and available stock units.
*   **Invoice Generation:** Seamless multi-item cart management with dynamic total calculations.
*   **Database Synchronization:** Direct storage of items, records, and linked invoices inside a relational database.
*   **Transaction Safety:** Utilizes SQL ACID property rollbacks if any individual part of an item billing sequence fails.

## ️ Tech Stack & Skills Used

*   **Language:** Java 17+
*   **GUI Framework:** Java Swing
*   **Database Engine:** PostgreSQL
*   **Database Connectivity:** JDBC (Java Database Connectivity)

##  Project Structure

```text
src/
└──-----
        ├── database/
        │   └── DBConnection.java    # Database configuration & drivers
        ├── model/
        │   └── Product.java         # Core data structure objects
        └── view/
            └── POSFrame.java        # Front-end forms and operational logic
```

##  Prerequisites & Setup

### 1. Database Configuration
Ensure that PostgreSQL is installed and active on your machine. Log into your command line wrapper or pgAdmin tool and set up your environment schemas:

```bash
psql -U postgres -c "CREATE DATABASE pos_db;"
```

Execute the database layout generation queries inside `pos_db`:

```sql
CREATE TABLE products (
    product_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL    
);

CREATE TABLE invoices (
    invoice_id SERIAL PRIMARY KEY,
    invoice_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(10, 2) NOT NULL
);

CREATE TABLE invoice_items (
    item_id SERIAL PRIMARY KEY,
    invoice_id INT REFERENCES invoices(invoice_id) ON DELETE CASCADE,
    product_id INT REFERENCES products(product_id),
    quantity INT NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL
);
```

### 2. Update Credentials
Open `src/database/DBConnection.java` and adjust your specific environment credentials:
```java
private static final String URL = "jdbc:postgresql://localhost:5432/pos_db";
private static final String USER = "YOUR_POSTGRES_USER"; 
private static final String PASSWORD = "YOUR_POSTGRES_PASSWORD";
```

### 3. Dependency Configuration
Download the official [PostgreSQL JDBC Driver JAR file](https://postgresql.org). Add this file directly into your integrated IDE build-path dependencies (Eclipse, IntelliJ IDEA, or NetBeans) before initializing compile routines.

##  Running the Application

Locate the `POSFrame.java` utility within your project tree structure and run it directly via your system terminal or execution configuration tools:

```bash
javac com/pos/view/POSFrame.java
java com.pos.view.POSFrame
```
