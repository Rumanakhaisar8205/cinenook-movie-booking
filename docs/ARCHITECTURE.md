# Architecture and data model

## Application architecture

```mermaid
flowchart LR
    A[Browser: HTML / Bootstrap / JS] -->|JSON REST API| B[Spring Security]
    B --> C[REST controllers + DTO validation]
    C --> D[Service layer]
    D --> E[Spring Data repositories]
    E --> F[(H2 or PostgreSQL)]
    D --> G[TicketPricing: Standard / Premium]
    D --> H[PaymentProcessor: Demo implementation]
```

The UI is served by Spring Boot from the static directory, on the same port as the API.
There is no separate node server. The browser uses fetch() to send JSON; it never queries
the database or chooses the actual final price. DTOs define request and response fields
so account hashes and JPA internals are not returned.

## Entity relationship diagram

```mermaid
erDiagram
    ACCOUNT ||--o{ BOOKING : places
    MOVIE ||--o{ MOVIE_SHOW : scheduled
    THEATRE ||--o{ MOVIE_SHOW : hosts
    MOVIE_SHOW ||--o{ SEAT : contains
    MOVIE_SHOW ||--o{ BOOKING : receives
    BOOKING ||--|{ BOOKING_DETAIL : includes
    SEAT ||--o{ BOOKING_DETAIL : reserved_history
    BOOKING ||--|| PAYMENT : has
    ACCOUNT {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
    }
    MOVIE {
        bigint id PK
        varchar title
        varchar genre
        integer duration
        varchar language
        varchar certificate
        varchar artwork
        boolean active
    }
    THEATRE {
        bigint id PK
        varchar name
        varchar location
    }
    MOVIE_SHOW {
        bigint id PK
        bigint movie_id FK
        bigint theatre_id FK
        datetime starts_at
        varchar screen_name
        decimal base_price
    }
    SEAT {
        bigint id PK
        bigint show_id FK
        varchar seat_number
        varchar category
        varchar status
    }
    BOOKING {
        bigint id PK
        varchar reference UK
        bigint account_id FK
        bigint show_id FK
        decimal total
        varchar status
        datetime booked_at
    }
    BOOKING_DETAIL {
        bigint id PK
        bigint booking_id FK
        bigint seat_id FK
        decimal price
    }
    PAYMENT {
        bigint id PK
        bigint booking_id FK,UK
        varchar transaction_id UK
        decimal amount
        varchar status
    }
```

### Table relationships

- An account makes many bookings; an account role is CUSTOMER or ADMIN.
- A movie may have many shows; each show belongs to one theatre and one movie.
- Seats are show-specific, so A1 at 11:30 and A1 at 19:30 are different database rows.
- BookingDetail resolves booking-to-seat membership. It retains the purchased price,
  so historical records are not affected by future show pricing.
- A cancelled booking remains in history; its former seats can be used in new bookings.
- Payment is one-to-one with booking. Unique booking_id prevents two payment records.
- Unique (show_id, seat_number) prevents duplicate seat labels per show.
- Unique (theatre_id, screen_name, starts_at) prevents identical show schedules.
- No deletion of movie history: archive toggles the movie's active flag.

## Class design — abstractions and associations

```mermaid
classDiagram
    class Account {
      -Long id
      -String email
      -String passwordHash
      -Role role
    }
    class Movie {
      -String title
      -boolean active
      +update()
      +archive()
    }
    class Theatre
    class MovieShow
    class Seat {
      -Status status
      +reserve()
      +release()
    }
    class Booking {
      -BigDecimal total
      -Status status
      +addSeat()
      +confirmPayment()
      +cancel()
    }
    class BookingDetail
    class Payment
    class TicketPricing {
      <<abstract>>
      #surcharge() BigDecimal
      +price(BigDecimal) BigDecimal
    }
    class StandardPricing
    class PremiumPricing
    class PaymentProcessor {
      <<interface>>
      +charge(amount) String
      +refund(transactionId, amount)
    }
    class DemoPaymentProcessor
    class BookingService {
      +book()
      +cancel()
      +history()
    }
    Movie "1" --> "*" MovieShow
    Theatre "1" --> "*" MovieShow
    MovieShow "1" --> "*" Seat
    Account "1" --> "*" Booking
    MovieShow "1" --> "*" Booking
    Booking "1" *-- "*" BookingDetail
    Booking "1" *-- "1" Payment
    BookingDetail "*" --> "1" Seat
    TicketPricing <|-- StandardPricing
    TicketPricing <|-- PremiumPricing
    PaymentProcessor <|.. DemoPaymentProcessor
    BookingService ..> PaymentProcessor
    BookingService ..> Booking
```

The user's reference UML uses Admin inheriting User. We deliberately use Account with
a Role enum for authentication and authorization so a single accounts table is enough;
meaningful Java inheritance is demonstrated through TicketPricing subclasses instead.

## Booking transaction

```mermaid
sequenceDiagram
    actor Customer
    participant UI
    participant API as BookingController
    participant Service as BookingService
    participant DB as Database
    participant Pay as DemoPaymentProcessor
    Customer->>UI: Select seats and confirm
    UI->>API: POST /api/bookings with IDs and Bearer token
    API->>Service: validate input + identity
    Service->>DB: Begin transaction and lock show row
    Service->>DB: Load selected seats for that show
    alt Seats available
        Service->>Service: Calculate price by category
        Service->>Pay: Simulate charge
        Pay-->>Service: Demo transaction ID
        Service->>DB: Save booking, details, payment and booked seat status
        Service->>DB: Commit and unlock
        API-->>UI: 201 + ticket
    else Already booked or invalid
        Service->>DB: Roll back, unlock
        API-->>UI: 409 or 400
    end
```

Locking the show row serializes all booking and cancellation writes for that show.
The second transaction reads the updated seat status after the first commits. In real
high-volume cinemas, use finer-grained seat locks with stable ordering, expiring holds
and real payment idempotency rather than a provider call inside a DB transaction.

Cancellation locks the booking and show, checks ownership and future show time,
changes the payment and booking statuses and releases seats in one transaction.

## JDBC and JPA

JDBC is the Java database-driver API. Spring Boot configures a DataSource via the
application properties, Hibernate maps Java classes annotated with @Entity to tables,
and Spring Data JPA implements repositories. The H2 and PostgreSQL JDBC drivers are
dependencies in pom.xml. You do not manually open a connection in each REST method.

Example SQL for a PostgreSQL client or an H2 database viewer (do not edit live data):

```sql
SELECT id,title,genre,duration FROM movies WHERE active = TRUE;
SELECT id,seat_number,status FROM seats WHERE show_id = 1 ORDER BY id;
SELECT b.reference,b.total,b.status,a.email
FROM bookings b JOIN accounts a ON b.account_id=a.id;
SELECT b.reference,m.title,s.seat_number,d.price
FROM booking_details d
JOIN bookings b ON d.booking_id=b.id
JOIN movie_shows sh ON b.show_id=sh.id
JOIN movies m ON sh.movie_id=m.id
JOIN seats s ON d.seat_id=s.id;
```
