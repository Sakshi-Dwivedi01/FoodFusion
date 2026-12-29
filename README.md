# Food Fusion — Full-Stack Food Ordering & Dining Platform

**Food Fusion** is a Zomato-inspired full-stack food ordering and restaurant discovery platform built with **Java 17+**, **Spring Boot 3**, **Spring Security (JWT + BCrypt)**, **Spring Data JPA**, **H2 / MySQL**, and **HTML5 / CSS3 / Vanilla JavaScript**.

## Features

- **Delivery, Dining Out & Food Fusion Gold (`index.html`)**: Switch between Delivery, Dining Out (instant table booking), and Food Fusion Gold (free delivery + ₹40 extra discount on orders ≥ ₹299 at Gold Partner kitchens). Includes city selector, live autocomplete search across restaurants & dishes, category carousel, top brands strip, curated collections, filter pills, and sorting.
- **Restaurant Menu, Dish Quick-View & Table Booking (`restaurant.html`)**: Veg-only toggle, menu search, category sidebar, official Veg/Non-Veg marks, interactive Add / `+/-` quantity steppers, cross-restaurant cart protection, dish quick-view modal, promo code strip, instant table reservations, and customer review submission.
- **Persistent Cart & Checkout (`checkout.html`)**: Guest cart in `localStorage` automatically synced to the backend upon login, saved delivery addresses + inline address creation, delivery partner tip selector, cooking instructions, promo coupon validation (`FUSION50`, `WELCOME100`, `FEAST20`, `FREEDEL`), and payment options (UPI, Card, Food Fusion Wallet, Cash on Delivery).
- **Live Route Map, Order Tracking & Table Bookings (`orders.html`)**: Animated Kitchen → Rider → Home SVG delivery map, 5-stage order tracker (`PLACED` → `CONFIRMED` → `PREPARING` → `OUT_FOR_DELIVERY` → `DELIVERED`), auto-track live demo, printable receipts, cancellation with instant wallet refund, one-click reorder, and table reservation management.
- **User Profile, Wallet & Gold (`profile.html`)**: Profile editing, Food Fusion Wallet top-up, Food Fusion Gold subscription, address book management, and bookmarked restaurants.
- **Partner & Admin Portal (`admin.html`)**: Revenue & order KPIs, live order status management, table booking management, restaurant creation & open/closed toggling, and menu dish CRUD.

## Demo Accounts

- **Customer**: `user@foodfusion.com` / `user123` (₹1,250 wallet balance)
- **Partner Admin**: `admin@foodfusion.com` / `admin123`

## Running Locally

Requires **Java 17+** and **Maven 3.8+**:

```bash
cd FoodFusion
mvn spring-boot:run
```

Or on Windows, run:

```bat
run-foodfusion.cmd
```

Then open **http://localhost:8080** in your browser.

### Using MySQL Instead of H2
Create a MySQL database `foodfusion_db` (or let `createDatabaseIfNotExist=true` create it) and run:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```
