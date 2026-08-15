# Library Management System

An in-memory Java application that manages a library catalog, patrons, lending, branch inventories, reservations, and book recommendations. It is intentionally framework-free: there is no database, web API, or Spring Boot dependency.

## Features

### Core library operations

- Add, update, remove, and search catalogued books by ISBN, title, or author.
- Add and update patrons while preserving borrowing history.
- Check out and return physical book copies.
- View available and borrowed inventory.

### Advanced features

- Support multiple branches and transfer available copies between branches.
- Reserve an unavailable title at a branch using a first-in, first-out queue.
- Notify the next patron when a reserved copy is returned.
- Recommend available books using either genre-based or author-based history.

## Design summary

`Book` represents a catalogued title, while `BookCopy` represents one physical lendable item. This distinction allows multiple copies of one ISBN to exist at different branches.

Two design patterns are used:

- **Observer:** reservation availability notifications use `AvailabilityObserver`.
- **Strategy:** recommendations use interchangeable `RecommendationStrategy` implementations.

Full decisions, data structures, SOLID principles, and limitations are documented in [DESIGN.md](DESIGN.md).

## Project structure

```text
java/
  Main.java                  Runnable end-to-end demonstration
  entity/                    Domain objects: Book, BookCopy, Patron, Branch, Reservation
  service/                   Application use cases and coordination
  observer/                  Reservation notification Observer pattern
  strategy/                  Recommendation Strategy pattern
  exception/                 Domain exception placeholders
```

## Run the demo

Requirements: JDK 21 or a Java version that supports `Stream.toList()`.

```powershell
$javaFiles = Get-ChildItem -Path java -Recurse -Filter *.java | ForEach-Object FullName
javac -d out $javaFiles
java -cp out Main
```

The demo creates books, branches, copies, and patrons; checks out and returns a book; sends a reservation notification; transfers a copy; and prints recommendations.

## Evaluation-criteria mapping

| Criterion | Evidence in the project |
|---|---|
| Correct implementation | `LibraryService` manages catalog, patrons, lending, search, inventory, transfer, reservations, and recommendations. `Main` exercises the end-to-end flow. |
| OOP and SOLID | Encapsulated entity state, immutable identifiers, behaviour methods, focused classes, and interface-based extension points. |
| Design patterns | Observer for availability notifications; Strategy for author/genre recommendations. |
| Code quality | Package-based organization, meaningful names, validation helpers, private lookup methods, and unmodifiable collection views. |
| Documentation | This README explains usage and scope; [DESIGN.md](DESIGN.md) records architecture, rules, patterns, and trade-offs. |

## Current scope and limitation

The project is a single-process, in-memory assignment implementation. A production version would add persistence, authentication, transactions/concurrency controls, reservation expiry, and an external notification channel.
