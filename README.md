# Billing and collections system

A small business issues invoices, records payments and sends statements of account. All sample data is made up.

## Screenshots
All names and amounts are made up.

**Invoices**
![Invoice list with balances and status](docs/screenshots/invoices.png)

**Payments**
![An invoice with a partial payment and the payment form](docs/screenshots/payment.png)

**Aging report**
![Open balances by age](docs/screenshots/aging.png)

**Statement of account (PDF)**
![Statement of account for one customer](docs/screenshots/statement.png)

## Features
- Customers and invoices, with sequential document numbers (`INV-000001`, `OR-000001`)
- Partial payments, with a rule that blocks collecting more than the open balance
- Void for invoices that have no payments
- Aging report (current, 1–30, 31–60, 61–90, over 90 days past due)
- Statement of account as a PDF (JasperReports)
- Roles: **admin** (everything), **billing** (customers and invoices), **cashier** (payments)

## Technologies
Java 21, Spring Boot 3, Spring MVC, Spring Security, MyBatis, Thymeleaf, Bootstrap, DataTables, JasperReports, H2 or MySQL, JUnit

## Run the demo
Needs Java 21 and Maven. No database to install.

    mvn package
    java -jar target/billing-collections-1.0.0.jar

Open http://localhost:8090 and sign in as `admin`, `billing` or `cashier`. The demo password is `app.demo.password` in `src/main/resources/application.properties`. The screens load Bootstrap and DataTables from a CDN, so they need internet access.

The default settings are for a demo on your own computer. Do not put them on a public server.

## Run with MySQL
Create an empty database and user, set `DB_URL`, `DB_USER`, `DB_PASSWORD` and `ADMIN_PASSWORD` (first run only), then:

    java -jar target/billing-collections-1.0.0.jar --spring.profiles.active=mysql

To run the tests on MySQL, set `TEST_DB_URL` (an empty test database), `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`, then run `mvn test`. Tested on MySQL 8.0.

## Database
    customers 1──* invoices 1──* payments
    users                document_sequences

## Design decisions
- **Two cashiers, one balance:** the balance check and the update are a single SQL statement (`applyPayment`). The database locks the row, so the second payment is checked against the new balance. A test sends 8 payments at once.
- **No duplicate numbers:** the sequence row is locked with `SELECT ... FOR UPDATE` until the transaction ends. A failed payment rolls back and leaves no gap.
- **Reports as of a date:** balances are computed from payment dates, so an earlier aging report shows what was open then.

## Not included yet
Screens to manage users, payment reversal, editing customers or invoices, and database migration tooling (the schema is in `schema.sql`).
