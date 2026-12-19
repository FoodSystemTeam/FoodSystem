<div align="center">

# 🍔 Smart Food Delivery Management System

### A Java & JavaFX Desktop Application for Restaurant Ordering and Delivery Management

**Software Engineering — Phase 2 | December 2026**

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/UI-JavaFX-2374C6)
![Maven](https://img.shields.io/badge/Build-Apache%20Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit](https://img.shields.io/badge/Testing-JUnit%205-25A162?logo=junit5&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-558%20Passing-2EA44F)
![Quality Gate](https://img.shields.io/badge/SonarQube%20Cloud-Passed-2EA44F)

A desktop food delivery system connecting **customers, restaurants, managers, and delivery drivers** through an organized, service-driven application.

[Main Features](#-main-features) · [Screenshots](#-application-screenshots) · [Architecture](#-system-architecture) · [Quality](#-testing--code-quality) · [Getting Started](#-getting-started)

</div>

---

## 📋 Project Overview

**Smart Food Delivery** is a Java 17 desktop application built with **JavaFX** and **Apache Maven**. Customers can browse available restaurants, select menu items, place orders, pay by cash, and track delivery progress. Managers can review incoming orders, assign eligible drivers, and advance orders through valid lifecycle states.

The user interface communicates with a shared service layer instead of implementing business rules in screens. The backend provides authentication, order validation, billing, payment processing, distance-aware driver assignment, state transitions, and role-specific notifications.

The current implementation uses **in-memory repositories** initialized by `AppContext`; it does **not** require an external database server. Repository data is not durable across application restarts.

### 🎯 Project Goals

- Deliver a working end-to-end customer-to-manager order workflow.
- Apply **object-oriented principles** and established software design patterns.
- Separate **presentation, services, models, and data access** for maintainability and testing.
- Demonstrate code quality using **JUnit 5, JaCoCo, GitHub Actions, and SonarQube Cloud**.
- Document the system with **Javadoc and UML diagrams**.

---

## ✨ Main Features

### 🔐 Authentication & Role-Based Access

- Authenticate users using the `AuthService` and stored password hashes.
- Select a **Customer** or **Manager** workspace at sign-in.
- Verify that the authenticated account's role matches the selected workspace.
- Prevent unauthorized access to role-specific views and operations.
- Clear prior session, basket, and checkout data on logout or unsuccessful sign-in.
- Switch between **English and Arabic**, including right-to-left layout support.

### 🍽️ Restaurant Discovery & Menu Browsing

- Browse a catalog of restaurants, with search and availability filters.
- Open a restaurant to explore its menu and available items.
- Choose item quantities and add selections to a shared basket.
- Prevent placing items from multiple restaurants into one basket.
- Reject empty orders, nonpositive quantities, and unavailable menu items.

### 🛒 Basket & Checkout

- Review selected dishes, quantities, and item totals before ordering.
- Provide delivery address, contact number, and customer location coordinates.
- Validate latitude, longitude, phone format, and mandatory delivery information.
- Create the order using `OrderService`, `OrderValidator`, and `OrderFactory`.
- Retain the active checkout order and support recovery if billing is interrupted.
- Avoid creating duplicate orders when a customer returns to an unfinished checkout.

### 💵 Billing & Cash Payment

- Calculate item totals and delivery charges through the billing service.
- Apply order-specific delivery fees and configurable pricing/discount strategies.
- Prevent negative final bill amounts.
- Process **cash payment** using the payment workflow.
- Reject duplicate payments and payments for invalid or cancelled orders.
- Keep the bill separate from the result of an individual payment attempt.

### 📦 Customer Orders & Tracking

- Display orders belonging to the signed-in customer.
- View current order status, payment information, delivery details, and assigned driver when available.
- Track a typical order through:

  `PENDING → CONFIRMED → PREPARING → READY → OUT_FOR_DELIVERY → DELIVERED`

- Allow customer cancellation only while the order's current state permits it.
- Refresh the UI after a successful status operation.

### 👨‍💼 Manager Dashboard & Order Processing

- View incoming customer orders with order totals, items, addresses, and payment status.
- Assign a delivery driver to an eligible unassigned order.
- Advance orders through permitted status transitions.
- Block dispatch to `OUT_FOR_DELIVERY` when no driver has been assigned.
- Protect manager-only operations with role checks.

### 🚴 Driver Assignment & Delivery Rules

- Select a driver explicitly or through the **Nearest Driver** selection strategy.
- Check driver availability, delivery distance, and item capacity before assignment.
- Calculate a pickup-plus-delivery route distance using restaurant, driver, and customer coordinates.
- Support multiple driver types: **Bicycle, Motorcycle, Car, and Electric Vehicle**.
- Use polymorphic `canDeliver` rules instead of hard-coding each vehicle type into the assignment service.
- Mark assigned drivers as busy and release them when appropriate lifecycle transitions finish.

### 🔔 Notifications & Event Handling

- Publish events when an order is placed, a driver is assigned, or a status changes.
- Notify customers, restaurants, and drivers through separate observer implementations.
- Share a single `OrderEventPublisher` across order, status, and delivery services.
- Publish lifecycle events after the associated persistence operation succeeds.
- Isolate observer failures so one failed notification does not block other subscribers.

### 🧩 Multiple Order Types & Pricing Policies

- Create **Standard**, **Express**, and **Scheduled** orders using a Simple Factory.
- Apply different order-specific delivery rules; Express orders add a surcharge.
- Require a valid future delivery time for scheduled orders.
- Select pricing, discount, and driver-selection policies through the **Strategy Pattern**.

---

## 🖥️ Application Screenshots

The following screenshots were captured from the JavaFX application. Click an image to open the full-size version.

### Welcome & Login

[![Welcome landing screen](docs/screenshots/landing.png)](docs/screenshots/landing.png)

| Customer / Manager Login | Restaurant Catalog |
|:---:|:---:|
| [![Role-aware login screen](docs/screenshots/login.png)](docs/screenshots/login.png) | [![Restaurant catalog](docs/screenshots/restaurant-catalog.png)](docs/screenshots/restaurant-catalog.png) |

### Checkout & Order Payment

| Basket and Delivery Details | Order Total and Cash Payment |
|:---:|:---:|
| [![Checkout delivery form](docs/screenshots/checkout-details.png)](docs/screenshots/checkout-details.png) | [![Checkout payment section](docs/screenshots/checkout-payment.png)](docs/screenshots/checkout-payment.png) |

### Order Tracking & Management

| Customer Order Tracking | Manager Order Management |
|:---:|:---:|
| [![Customer status tracking](docs/screenshots/order-tracking.png)](docs/screenshots/order-tracking.png) | [![Manager orders](docs/screenshots/manager-orders.png)](docs/screenshots/manager-orders.png) |

---

## 🏗️ System Architecture

The application follows a **layered, service-oriented desktop architecture**:

```text
                 ┌────────────────────────────────┐
                 │    JavaFX User Interface       │
                 │ Customer / Manager Workspaces  │
                 └───────────────┬────────────────┘
                                 │ AppContext (shared services)
                 ┌───────────────▼────────────────┐
                 │         Service Layer          │
                 │ Auth · Menu · Orders · Billing │
                 │ Payment · Delivery · Status    │
                 └───────┬──────────────┬─────────┘
                         │              │
           ┌─────────────▼──────┐  ┌────▼────────────────┐
           │ Domain Models &    │  │ Event Publisher &   │
           │ Validation Rules   │  │ Notification Observers│
           └─────────────┬──────┘  └─────────────────────┘
                         │
                 ┌───────▼────────────────────────┐
                 │    Repository Interfaces      │
                 │ & In-Memory Implementations   │
                 └────────────────────────────────┘
```

**Core components**

- **UI & Navigation:** `FoodDeliveryApp`, `AppNavigator`, `LoginView`, `RestaurantCatalogPane`, `CheckoutPane`, `OrderStatusPane`.
- **Composition & Session:** `AppContext` holds shared repositories, services, user session, basket, and checkout state.
- **Service Layer:** `AuthService`, `OrderService`, `OrderStatusService`, `BillingService`, `PaymentService`, and `DeliveryAssignmentService`.
- **Repository Layer:** Interfaces abstract in-memory user, restaurant, menu, order, payment, and driver storage.
- **Event Layer:** `OrderEventPublisher` notifies customer, restaurant, and driver observers.

### 📐 UML Diagrams

| Architecture View | Diagram |
|---|---|
| Domain Model | [View Diagram](docs/uml/domain-model.png) · [PlantUML Source](docs/uml/domain-model.puml) |
| Service Layer | [View Diagram](docs/uml/service-layer.png) · [PlantUML Source](docs/uml/service-layer.puml) |
| Repository Layer | [View Diagram](docs/uml/repository-layer.png) · [PlantUML Source](docs/uml/repository-layer.puml) |
| Simple Factory | [View Diagram](docs/uml/simple-factory.png) · [PlantUML Source](docs/uml/simple-factory.puml) |
| Strategy | [View Diagram](docs/uml/strategy.png) · [PlantUML Source](docs/uml/strategy.puml) |
| Observer | [View Diagram](docs/uml/observer.png) · [PlantUML Source](docs/uml/observer.puml) |

*The UML figures are architecture/design views of the system and are supplied alongside their editable PlantUML sources.*

---

## 🧠 Design Patterns

### 1. Simple Factory — Order Creation

`OrderFactory.create(...)` selects the correct order implementation based on `OrderType`:

- `StandardOrder`
- `ExpressOrder`
- `ScheduledOrder`

This keeps order-construction choices outside the UI and simplifies `OrderService`.

![Simple Factory UML](docs/uml/simple-factory.png)

### 2. Strategy — Replaceable Business Policies

Strategy abstractions make behavior interchangeable without rewriting the calling service:

- **Pricing:** `NormalPricingStrategy` / `PeakHourPricingStrategy`.
- **Discount:** selectable discount strategies.
- **Driver selection:** `DriverSelectionStrategy` / `NearestDriverStrategy`.

![Strategy UML](docs/uml/strategy.png)

### 3. Observer — Order Lifecycle Notifications

`OrderEventPublisher` sends `ORDER_PLACED`, `DRIVER_ASSIGNED`, and `STATUS_CHANGED` events to registered observers:

- `CustomerNotificationObserver`
- `RestaurantNotificationObserver`
- `DriverNotificationObserver`

![Observer UML](docs/uml/observer.png)

---

## 🛠️ Technology Stack

| Category | Technology / Tool | Purpose |
|---|---|---|
| Language | Java 17 | Application logic and models |
| Desktop UI | JavaFX | Customer and manager screens |
| Build | Apache Maven | Dependency management and builds |
| Tests | JUnit 5 | Unit and regression testing |
| Test support | Mockito & TestFX | Service isolation and JavaFX UI tests |
| Coverage | JaCoCo 0.8.16 | Test-coverage reporting |
| Static analysis | SonarQube Cloud (SonarCloud) | Maintainability, reliability, and code analysis |
| CI | GitHub Actions | Automated project verification |
| API docs | Maven Javadoc Plugin | HTML class and API documentation |
| Diagrams | UML / PlantUML | Design documentation |

---

## 🧪 Testing & Code Quality

The final `main` revision was verified at **commit `8a951c0`** on **December 19, 2026**.

### ✅ Automated Tests

| Test Result | Value |
|---|---:|
| Tests run | **558** |
| Passed | **558** |
| Failures | **0** |
| Errors | **0** |
| Skipped | **0** |
| Build | **SUCCESS** |

Test coverage includes service logic, role authorization, order/driver consistency, billing and payment behavior, notification events, and JavaFX workflow checks.

### 📊 JaCoCo Coverage — Local Maven Report

| Metric | Result |
|---|---:|
| **Line coverage** | **89.29%** |
| Instruction coverage | 89.76% |
| Branch coverage | 74.47% |
| Service-layer instruction coverage | 97% |
| Service-layer branch coverage | 93% |
| Analyzed classes | 99 |

Generate the report locally using `mvn clean verify`, then open `target/site/jacoco/index.html` in your working copy (the generated file is not committed to GitHub).

### 🔎 SonarQube Cloud — Final Project Analysis

| Indicator | Final Result |
|---|---:|
| Quality Gate | **Passed** |
| Overall coverage | **86.1%** |
| Duplicated lines | **3.8%** |
| Open / confirmed issues | **0** |
| Security / Reliability / Maintainability issues | **0 / 0 / 0** |
| Security hotspots reviewed | **100%** |

[**View the SonarQube Cloud project dashboard**](https://sonarcloud.io/project/overview?id=FoodSystemTeam_FoodSystem)

> **Coverage note:** JaCoCo local *line coverage* and SonarQube Cloud *overall coverage* are different reported metrics. Both are shown with their own scope rather than treated as interchangeable.

### 🔧 Examples of Refactoring and Reliability Improvements

- **Clearer naming:** Renamed the default pricing multiplier constant to `DEFAULT_MULTIPLIER`, distinguishing it from the configured instance value.
- **Extract Constant:** Centralized reused “order not found” and “restaurant not found” text into `ServiceMessages`.
- **Extract Class / Observer:** Moved customer notification formatting out of the order-status service into dedicated observers.
- **Safe dispatch:** Blocked `OUT_FOR_DELIVERY` when no driver is assigned.
- **Recovery on failed saves:** Restored order/driver state if a repository operation failed; this is a safeguard for the current in-memory implementation, not a database transaction guarantee.

---

## 🚀 Getting Started

### Prerequisites

- **JDK 17** installed and available in `PATH`.
- **Apache Maven** installed and available in `PATH`.
- **Git** to clone the repository.
- A supported desktop environment for JavaFX; JavaFX needs a graphical display to launch the UI.

Confirm your environment:

```bash
java -version
mvn -version
git --version
```

### 1. Clone the Repository

```bash
git clone https://github.com/FoodSystemTeam/FoodSystem.git
cd FoodSystem
```

*If the repository is private, authenticate with a GitHub account that has access.*

### 2. Compile and Verify

```bash
mvn clean verify
```

The build compiles the project, runs its configured test suites, and generates the JaCoCo coverage report.

### 3. Run the JavaFX Application

```bash
mvn javafx:run
```

Sign in with a user account available in the application's seeded in-memory data and select the matching Customer or Manager role.

### 4. Generate API Documentation

```bash
mvn javadoc:javadoc
```

Open the generated documentation:

- **Windows PowerShell:** `Start-Process .\target\site\apidocs\index.html`
- **macOS:** `open target/site/apidocs/index.html`
- **Linux:** `xdg-open target/site/apidocs/index.html`

![Generated Javadoc API overview](docs/screenshots/javadoc-overview.png)

### 5. Open the Coverage Report

After successful verification:

- **Windows PowerShell:** `Start-Process .\target\site\jacoco\index.html`
- **macOS:** `open target/site/jacoco/index.html`
- **Linux:** `xdg-open target/site/jacoco/index.html`

> **Windows tip:** Close any running JavaFX instance before `mvn clean verify`; Windows can lock images copied into `target/classes` while the application is open.

---

## 📁 Project Structure

```text
FoodSystem/
├── .github/
│   └── workflows/                 # Continuous integration
├── docs/                          # README-supporting assets
│   ├── screenshots/               # Real JavaFX and Javadoc screenshots
│   └── uml/                       # UML images and PlantUML sources
├── src/
│   ├── main/
│   │   ├── java/com/kareem/fooddelivery/
│   │   │   ├── ui/                # JavaFX screens and shared context
│   │   │   ├── model/             # Orders, drivers, users, etc.
│   │   │   ├── service/           # Application business operations
│   │   │   ├── repository/        # Repository abstractions and stores
│   │   │   ├── notification/      # Publisher and observers
│   │   │   ├── factory/           # OrderFactory
│   │   │   └── strategy/          # Replaceable business policies
│   │   └── resources/             # Application assets
│   └── test/                       # Automated test sources
├── pom.xml                         # Maven build configuration
└── README.md                       # This guide
```

The `docs/` directories in this diagram contain supporting assets for the README. Maven-generated files under `target/` are **build outputs**, not source files that must be committed.

---

## 👥 Development Team

| Member | Primary Contribution |
|---|---|
| **Hamza Firas Abu Hantash** | Testing, QA, regression tests, coverage and quality verification |
| **Islam Akram Abu Awwad** | JavaFX frontend, end-to-end integration, Javadoc and UML |
| **Kareem Ziad Najjar** | Backend services, domain models, design patterns and reliability fixes |

**Course:** Software Engineering  
**Instructor:** Dr. Haya Samaana  
**Project:** Smart Food Delivery Management System — Phase 2

---

<div align="center">

### 🍕 Built with Java, tested with care, and designed around clean object-oriented architecture.

[Back to Top](#-smart-food-delivery-management-system)

</div>
