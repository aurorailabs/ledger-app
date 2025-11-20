# Ledger App

A Spring Boot application for managing person ledger with credit and debit transactions, including receipt file uploads.

## Features

- **Person Management**: Add and manage persons with their details (name, type, address)
- **Payment Management**: Add credit/debit payments with receipt file uploads
- **Balance Calculation**: Automatic calculation of final balance date-wise for each person
- **File Upload**: Upload receipt files when adding payments
- **Pagination**: Table pagination with options for 10, 20, or 30 records per page
- **Responsive Design**: Modern UI with sidebar navigation

## Tech Stack

- **Frontend**: HTML, CSS, JavaScript
- **Backend**: Java Spring Boot 3.5.7
- **Database**: MySQL
- **Build Tool**: Maven

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- MySQL 8.0 or higher

## Setup Instructions

### 1. Database Setup

1. Create a MySQL database:
```sql
CREATE DATABASE ledger_db;
```

2. Update database credentials in `src/main/resources/application.properties`:
```properties
spring.datasource.username=your_username
spring.datasource.password=your_password
```

### 2. Build and Run

1. Navigate to the project directory:
```bash
cd ledger-app
```

2. Build the project:
```bash
mvn clean install
```

3. Run the application:
```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### 3. File Upload Directory

The application will automatically create an `uploads` directory in the project root for storing receipt files. You can configure this in `application.properties`:

```properties
file.upload-dir=uploads
```

## Application Structure

### Backend

- **Entities**: `Person`, `Payment`, `PersonType`, `PaymentType`
- **Repositories**: `PersonRepository`, `PaymentRepository`
- **Services**: `PersonService`, `PaymentService`
- **Controllers**: `PersonController`, `PaymentController`, `HomeController`
- **DTOs**: `PersonDTO`, `PaymentDTO`, `PersonSummaryDTO`

### Frontend

- **Templates**: `index.html`, `add-person.html`, `add-payment.html`
- **Static Resources**: `css/style.css`, `js/app.js`

## API Endpoints

### Person APIs

- `GET /api/persons` - Get all persons
- `GET /api/persons/summaries?page=0&size=10` - Get paginated person summaries
- `GET /api/persons/{id}` - Get person by ID
- `POST /api/persons` - Create a new person

### Payment APIs

- `POST /api/payments` - Create a new payment (multipart/form-data)
- `GET /api/payments/person/{personId}` - Get all payments for a person
- `GET /api/payments/{paymentId}/file` - Download payment file
- `GET /api/payments/person/{personId}/latest-file` - Download latest payment file for a person

## Usage

1. **Add Person**: Click on "Add Person" in the sidebar, fill in the form with name, type, and address details, then submit.

2. **Add Payment**: Click on "Add Payment" in the sidebar, select a person from the dropdown, choose payment type (Debit/Credit), enter amount, optionally upload a receipt file, then submit.

3. **View Ledger**: The home page displays all persons with their latest payment information, including:
   - Person name
   - Type of person (Friend/Colleague/Relative/Other)
   - Payment type (Debit/Credit)
   - Current balance amount
   - Report file link (clickable to download)

4. **Pagination**: Use the pagination controls at the bottom to navigate through pages and change the number of records per page (10/20/30).

## Person Types

- Friend
- Colleague
- Relative
- Other

## Payment Types

- **Credit**: Money received (increases balance)
- **Debit**: Money paid (decreases balance)

## Balance Calculation

The application automatically calculates the balance for each person based on all their transactions:
- Credits increase the balance
- Debits decrease the balance
- Balance is calculated date-wise and stored with each transaction

## File Upload

- Supported file types: PDF, JPG, JPEG, PNG, DOC, DOCX
- Maximum file size: 10MB
- Files are stored in the `uploads` directory with unique names

## Notes

- The database schema is automatically created/updated on application startup (Hibernate DDL auto-update)
- All file uploads are stored with unique filenames to prevent conflicts
- The sidebar menu can be toggled by clicking the menu icon (☰) in the top-left corner

