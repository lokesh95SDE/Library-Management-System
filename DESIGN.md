# Design Documentation

## 1. Scope and assumptions

This project is an in-memory Java implementation of a Library Management System. It focuses on Java, object-oriented design, collections, SOLID principles, and design patterns. Persistence, databases, external APIs, authentication, and concurrent users are intentionally outside the scope.

Assumptions:

- An ISBN identifies a catalogued title/edition.
- A `copyId` identifies one physical book copy and is unique across all branches.
- A copy can be checked out by only one patron at a time.
- Reservations are branch-specific and are served in first-in, first-out order.

## 2. Architecture and responsibilities

```text
Main
  └── LibraryService
        ├── catalog: Book
        ├── patrons: Patron
        ├── branches: LibraryBranch → BookCopy
        ├── reservations: Reservation queue
        ├── availability observers
        └── recommendation strategy
```

| Class / interface | Responsibility |
|---|---|
| `Book` | Catalog metadata: ISBN, title, author, year, and genre. |
| `BookCopy` | Physical copy identity, availability state, and current branch. |
| `Patron` | Contact data, borrowed-copy IDs, and borrowing history. |
| `LibraryBranch` | Inventory of physical copies held by one branch. |
| `Reservation` | One patron's request for an ISBN at a branch. |
| `LibraryService` | Coordinates all application use cases and validates cross-entity rules. |
| `AvailabilityObserver` | Contract for receiving availability notifications. |
| `RecommendationStrategy` | Contract for ranking recommended books. |

### Why `Book` and `BookCopy` are separate

One title can have several physical copies at several branches. Storing availability and branch information directly on `Book` would incorrectly allow only one copy per ISBN. `BookCopy` solves this by holding copy-specific state while referencing shared `Book` metadata.

## 3. Data structures and algorithms

| Data structure | Purpose | Reason |
|---|---|---|
| `Map<String, Book>` | ISBN-to-book catalog | Average constant-time ISBN lookup. |
| `Map<String, BookCopy>` | Copy-ID inventory | Average constant-time lookup for return and transfer. |
| `Map<Integer, Patron>` | Patron-ID lookup | Average constant-time patron lookup. |
| `Map<String, LibraryBranch>` | Branch lookup | Average constant-time branch lookup. |
| `Map<String, Queue<Reservation>>` | Reservations per branch/title | Supports separate reservation queues. |
| `ArrayDeque<Reservation>` | Reservation queue | Efficient FIFO `offer` and `poll`. |
| Streams | Search and inventory filtering | Expressive filtering and list creation. |

Recommendations count a patron's past genres or authors with a map, then sort available books by descending score. Already-borrowed titles are excluded.

## 4. Main workflows

### Checkout

```text
Find Patron → find available BookCopy → Patron.borrowBook(copy)
                                      → BookCopy.markAsBorrowed()
                                      → record copy ID and history
```

### Return and reservation notification

```text
Find Patron and BookCopy → Patron.returnBook(copy) → BookCopy.markAsReturned()
                                              ↓
                                   remove next FIFO reservation
                                              ↓
                              notify all AvailabilityObserver instances
```

### Branch transfer

```text
Validate source, destination, and available copy
  → remove copy from source inventory
  → update copy branch ID
  → add copy to destination inventory
```

Borrowed copies cannot be transferred or removed.

## 5. OOP and SOLID principles

### Encapsulation

- Entity fields are private.
- ISBN, copy ID, and patron ID are immutable identifiers.
- `BookCopy` controls state changes through `markAsBorrowed`, `markAsReturned`, and `moveToBranch`.
- Patron history and borrowed-copy IDs are exposed as unmodifiable collections.

### SOLID

- **Single Responsibility:** entities model state and rules; `LibraryService` coordinates use cases; observers notify; strategies rank books.
- **Open/Closed:** new recommendation strategies and notification channels can be added without editing the existing service logic.
- **Liskov Substitution:** each implementation of `RecommendationStrategy` can replace another without changing callers.
- **Interface Segregation:** observer and recommendation interfaces each expose one focused operation.
- **Dependency Inversion:** `LibraryService` depends on `AvailabilityObserver` and `RecommendationStrategy` abstractions, not on email/SMS or a specific recommendation algorithm.

## 6. Design patterns

### Observer: reservation notification

`LibraryService` is the publisher. When a reserved copy is returned, it selects the first reservation and calls every `AvailabilityObserver`. `InMemoryNotificationObserver` stores the message for demonstration. An email or SMS observer can be added later without modifying reservation logic.

### Strategy: recommendations

`RecommendationStrategy` defines `recommend(...)`. `GenreBasedRecommendationStrategy` is the default; `AuthorBasedRecommendationStrategy` is selected at runtime with `setRecommendationStrategy(...)`. Both work with the same service method, `recommendBooks(...)`.

## 7. Evaluation criteria traceability

| Evaluation criterion | Design evidence |
|---|---|
| Required functionality | Catalog, patron, lending, search, availability, multi-branch transfer, reservation, and recommendation use cases are implemented by `LibraryService`. |
| OOP / SOLID | Entities protect invariants; responsibilities are separated; interfaces support substitution and extension. |
| Design patterns | Observer for notifications and Strategy for recommendation selection. |
| Code quality | Packages separate concerns; methods use validation and descriptive names; maps and queues fit the operations. |
| Documentation | README provides setup and usage; this document records the reasoning behind the design. |

## 8. Limitations and future improvements

- Reservations notify a patron but do not temporarily lock a copy for pickup.
- There is no due date, fine calculation, or loan record containing checkout/return timestamps.
- Data is lost when the program stops.
- Concurrent checkouts/transfers need transactions or locking in a production system.
- A production notification observer would use email, SMS, or push messaging.
