# Expense Splitter

A Splitwise-style web app for sharing expenses in a group. Friends add shared expenses, and the app works out **who owes whom** and suggests the **fewest payments** to settle up.
🔗 **Live demo:** https://expense-splitter-weld-six.vercel.app
> Hosted on free tiers: the first load may take ~1 minute while the server wakes up.

![Group page](docs/screenshots/group-balances.png)

## Features

- Register and log in with **JWT authentication** (passwords hashed with BCrypt)
- Create groups and add friends by email
- Add expenses with three split types: **equal**, **exact amounts** and **percentages**
- Shares always add up to the total, even when a bill can't divide evenly (₹100 among 3 becomes 33.34 + 33.33 + 33.33)
- Live **balances** for every member
- **Debt simplification**: at most n−1 payments to settle a group of n people
- Record payments ("mark as paid") and see the payment history
- Group data is private: non-members get **403 Forbidden**

## Screenshots

| Login | Groups |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Groups](docs/screenshots/groups.png) |

| Balances and settle up | Add an expense |
|---|---|
| ![Balances](docs/screenshots/group-balances.png) | ![Add expense](docs/screenshots/add-expense.png) |

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot, Spring Web (REST), Spring Security |
| Auth | JWT (jjwt), BCrypt |
| Database | MySQL 8, Spring Data JPA / Hibernate |
| Frontend | React, Vite |
| Testing | JUnit 5, AssertJ |

## Architecture

```mermaid
flowchart LR
    UI[React app] -->|REST + JWT| F[JwtAuthFilter]
    F --> C[Controllers]
    C --> S[Services]
    S --> R[Repositories]
    R --> DB[(MySQL)]
    S --> D[DebtSimplifier]
```

Requests pass through a JWT filter, then controller → service → repository. Business rules (membership checks, split validation, balances) live in the service layer.

## Database design

```mermaid
erDiagram
    USERS ||--o{ EXPENSE_GROUPS : creates
    USERS }o--o{ EXPENSE_GROUPS : "member of (group_members)"
    EXPENSE_GROUPS ||--o{ EXPENSES : has
    USERS ||--o{ EXPENSES : pays
    EXPENSES ||--o{ EXPENSE_SPLITS : "split into"
    USERS ||--o{ EXPENSE_SPLITS : owes
    EXPENSE_GROUPS ||--o{ SETTLEMENTS : has
    USERS ||--o{ SETTLEMENTS : "pays or receives"
```

An expense has one `expense_splits` row per person, so unequal splits are easy to store.

## How debts are simplified

1. For each person: **balance = total paid − total owed**, adjusted by recorded settlements. Balances always sum to zero.
2. Put people owed money (creditors) and people who owe (debtors) into two **priority queues**.
3. Repeatedly match the **largest debtor** with the **largest creditor**. The debtor pays the smaller of the two amounts.
4. Whoever still has a remainder goes back into the queue.

Each payment clears at least one person, so a group of *n* people needs at most **n − 1 payments**, in **O(n log n)** time. This greedy approach is not always the absolute minimum (that problem is NP-hard), but it is simple and very close in practice.

## Design decisions

- **`BigDecimal` for money**, never `double`, to avoid floating-point errors.
- **Rounding**: leftover paise are handed out one at a time, so shares always add up to the exact total.
- **DTOs** keep entities (and password hashes) out of API responses.
- **Stateless JWT** security with a filter, so the server keeps no sessions.
- **Global exception handler** returns clean JSON errors (400, 401, 403, 404).

## API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Log in, returns a JWT |
| GET | `/api/users/me` | Current user |
| POST | `/api/groups` | Create a group |
| GET | `/api/groups` | My groups |
| GET | `/api/groups/{id}` | Group details (members only) |
| POST | `/api/groups/{id}/members` | Add a member by email |
| POST | `/api/groups/{id}/expenses` | Add an expense (EQUAL, EXACT or PERCENTAGE) |
| GET | `/api/groups/{id}/expenses` | List expenses |
| GET | `/api/groups/{id}/balances` | Balance of every member |
| GET | `/api/groups/{id}/settle-suggestions` | Fewest payments to settle up |
| POST | `/api/groups/{id}/settlements` | Record a payment |
| GET | `/api/groups/{id}/settlements` | Payment history |

All endpoints except `/api/auth/**` need the header `Authorization: Bearer <token>`.

## Run it locally

**Prerequisites:** Java 21, MySQL 8, Node.js 20+

**1. Create the database**
```sql
CREATE DATABASE expense_splitter;
```

**2. Start the backend**
```bash
export DB_PASSWORD=your_mysql_password
./mvnw spring-boot:run
```
The API runs at `http://localhost:8080`. Tables are created automatically.
Optional: set `JWT_SECRET` (32+ characters). A development default is used if it is not set, so always set your own in production.

**3. Start the frontend**
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

**4. Run the tests**
```bash
./mvnw -Dtest=DebtSimplifierTest test
```

## Project structure

```
src/main/java/com/example/splitter
├── controller   REST endpoints
├── service      business logic, DebtSimplifier
├── repository   Spring Data JPA repositories
├── entity       JPA entities
├── dto          request and response objects
├── security     JWT service, filter, security config
└── exception    custom exceptions and global handler
frontend/        React app
```

## Future improvements

- Docker setup and CI
- Integration tests with Testcontainers
- Pagination for long expense lists
- Expense categories chart and PDF export
- Refresh tokens

## Author

Built by Abhi Sidhu. [GitHub]https://github.com/abhi25scs1003003762-stack · [LinkedIn]https://www.linkedin.com/in/abhi-sidhu-426b8137b/