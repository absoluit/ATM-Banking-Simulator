# ATM Banking Simulator
 
**Campus Bank** — a desktop ATM simulator built with JavaFX, multithreading (JavaFX `Task`) and JDBC/MySQL.
 
> **Educational simulation only.** All accounts, names and PINs are fictional. The application does not connect to any real bank, payment network or customer data.
 
- **Student:** Teagan Couto
- **Course / Assignment:** Java Programming – ATM Banking Simulator Lab
- **Date:** 12-02-2026
---
 
## 1. Features
 
- Login with account number and PIN (PINs stored as SHA-256 hashes, never displayed)
- Dashboard with customer name, masked account number and current balance
- Deposit and withdrawal with strict amount validation (positive, max two decimal places)
- Refresh balance
- Transaction history in a `TableView` (newest first)
- All database work runs on background threads, with a progress indicator, status messages and disabled buttons while processing
- Atomic transactions with row locking (`SELECT ... FOR UPDATE`) to prevent overdrafts under concurrent withdrawals
---
 
## 2. Software Versions
 
| Component | Version |
|---|---|
| JDK | Microsoft OpenJDK 25.0.5 |
| JavaFX | 21.0.6 (`javafx-controls`) |
| MySQL Server | 8.0 (instance "MySQL80") |
| MySQL Connector/J | 9.7.0 |
| IDE | IntelliJ IDEA |
| Build / dependency management | Maven (used only to manage the JavaFX and MySQL driver dependencies) |
 
---
 
## 3. Setup Instructions
 
### 3.1 Create the database
 
1. Start MySQL Server.
2. Open `database/campus_atm_db.sql` in MySQL Workbench (or any MySQL client) and run the entire script.
   - It creates the `campus_atm_db` database, the `accounts` and `transactions` tables, and two fictional sample accounts.
   - **Warning:** the script begins with `DROP DATABASE IF EXISTS campus_atm_db`, so running it resets all data.
### 3.2 Configure the database connection
 
Open `src/main/java/com/example/atmbankingsimulator/dao/DatabaseConnection.java` and set these three constants to match your MySQL installation:
 
```java
private static final String URL = "jdbc:mysql://localhost:3306/campus_atm_db";
private static final String USER = "root";
private static final String PASSWORD = "class123";   // <-- change to your MySQL password
```
 
The submitted project uses `root` / `class123` on `localhost:3306`.
 
### 3.3 Open and run the project
 
1. Open the project folder in IntelliJ IDEA.
2. If IntelliJ prompts, click **Load Maven Changes / Reload** so it downloads the JavaFX and MySQL Connector/J libraries. (If you prefer manual setup, add the JavaFX SDK libraries and the Connector/J JAR through *Project Structure → Modules → Dependencies* instead.)
3. Make sure the project SDK is JDK 21 or newer.
4. Run **`MainApp`** (`src/main/java/com/example/atmbankingsimulator/MainApp.java`).
The login window opens.
 
---
 
## 4. Sample Test Credentials (fictional)
 
| Account Number | Customer | PIN | Starting Balance |
|---|---|---|---|
| `1000000001` | Alice Johnson | `1234` | 500.00 |
| `1000000002` | Bob Smith | `5678` | 1000.00 |
 
---
 
## 5. Project Structure
 
```
ATM Banking Simulator/
├── pom.xml
├── database/
│   └── campus_atm_db.sql
├── src/main/java/
│   ├── module-info.java
│   └── com/example/atmbankingsimulator/
│       ├── MainApp.java                  # JavaFX entry point
│       ├── ConcurrencyDemo.java          # Console concurrency test (two threads)
│       ├── controller/
│       │   ├── LoginController.java      # Login screen + background login task
│       │   └── DashboardController.java  # Dashboard, deposit/withdraw, history window
│       ├── model/
│       │   ├── Account.java
│       │   └── BankTransaction.java
│       ├── dao/
│       │   ├── DatabaseConnection.java   # JDBC connection factory
│       │   ├── AccountDao.java           # Account queries, row locking, balance update
│       │   └── TransactionDao.java       # Insert/query transaction history
│       └── service/
│           ├── AtmService.java           # Business logic, validation, atomic transactions
│           └── AtmException.java         # User-friendly exception messages
└── README.md
```
 
**Differences from the suggested structure:** the package is `com.example.atmbankingsimulator`; the interface is built in Java code (no FXML); and two classes were added — `AtmException` (user-friendly error messages) and `ConcurrencyDemo` (the concurrency test).
 
---
 
## 6. Database Design
 
No changes were made to the suggested minimum schema.
 
**`accounts`** — `account_id` (PK, auto-increment), `account_number` (unique), `customer_name`, `pin_hash` (SHA-256), `balance` `DECIMAL(12,2)`, `created_at`
 
**`transactions`** — `transaction_id` (PK, auto-increment), `account_id` (FK → accounts), `transaction_type` (`DEPOSIT` / `WITHDRAWAL`), `amount` `DECIMAL(12,2)`, `balance_after` `DECIMAL(12,2)`, `transaction_time`
 
---
 
## 7. Design Notes
 
### Multithreading
Every database operation (login, refresh balance, deposit, withdrawal, transaction history) runs inside a JavaFX `Task` on a background daemon thread. The `Task`'s `setOnSucceeded` / `setOnFailed` handlers run on the JavaFX Application Thread, so all UI updates are thread-safe. While a task runs, the action buttons are disabled, a progress indicator is shown, and the status reads "Processing...". Results appear as "Successful" (green) or "Failed" (red).
 
### Transaction processing and data integrity
Each deposit or withdrawal is a single database transaction (`AtmService.processTransaction`):
 
1. Open a connection and `setAutoCommit(false)`
2. `SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE` (locks the row)
3. Validate that the account exists and, for withdrawals, that funds are sufficient
4. `UPDATE` the balance
5. `INSERT` the transaction-history row (with `balance_after`)
6. `commit()` if everything succeeded, otherwise `rollback()`
Money values use `BigDecimal` throughout. All SQL uses `PreparedStatement`, and all JDBC resources use try-with-resources.
 
### Why checking the balance in Java is not enough
If two sessions each read the balance (e.g. 500.00) before either writes, both pass the "sufficient funds" check and both withdraw, overdrawing the account. `SELECT ... FOR UPDATE` makes the second session wait until the first commits, so the second reads the up-to-date balance and is rejected if funds are no longer sufficient.
 
---
 
## 8. Concurrency Test
 
`ConcurrencyDemo.java` starts two threads that attempt to withdraw 400.00 each from Alice's account (starting balance 500.00) at the same moment, released together by a `CountDownLatch`.
 
**To run it:**
 
1. Reset Alice's account in MySQL Workbench:
```sql
USE campus_atm_db;
UPDATE accounts SET balance = 500.00 WHERE account_number = '1000000001';
TRUNCATE TABLE transactions;
```
2. Run `ConcurrencyDemo` from IntelliJ.
**Expected result:** exactly one withdrawal succeeds and one fails with "Insufficient funds." The final balance is 100.00 and is never negative.
 
**Recorded result:**
 
```
Starting balance: 500.00
Both ATMs ready. Firing...
ATM 1: withdraw 400.00 SUCCESS, balance 100.00
ATM 2: withdraw 400.00 FAILED - Insufficient funds.
Final balance: 100.00
```
 
---
 
## 9. Testing Checklist and Results
 
| Test | Action | Expected result | Result |
|---|---|---|---|
| Valid login | Log in as `1000000001` / `1234` | Dashboard opens for that account | [Pass] |
| Invalid login | Enter a wrong PIN | Access denied; no account details shown | [Pass] |
| Deposit | Deposit 50.00 | Balance rises by 50.00; history row inserted | [Pass] |
| Withdrawal | Withdraw 20.00 with sufficient funds | Balance falls by 20.00; history row inserted | [Pass] |
| Insufficient funds | Withdraw more than the balance | Rejected; balance unchanged | [Pass] |
| Invalid amount | Enter `0`, `-5`, `abc`, `5.123` | Validation error; no database change | [Pass] |
| Database unavailable | Stop MySQL and attempt an operation | Friendly error; interface stays responsive | [Pass] |
| Concurrent withdrawals | Two withdrawals together exceed balance | Only one succeeds; balance never negative | [Pass] |
| Refresh history | Complete a transaction and reload history | New transaction appears at the top | [Pass] |
 
---
