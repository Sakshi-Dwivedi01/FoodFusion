# FoodFusion — Full-Stack Food Ordering & Restaurant Discovery Platform

FoodFusion is a full-stack Zomato-inspired food ordering web application built with **Java 17**, **Spring Boot 3**, **Spring Security (JWT + BCrypt)**, **Spring Data JPA**, **H2 / MySQL**, and **HTML5 / CSS3 / Vanilla JavaScript**.

## Features

- **Restaurant Discovery (`index.html`)**: City switcher, live autocomplete search across restaurants & dishes, category carousel, curated collections, filter pills (Pure Veg, Rating 4.5+, Great Offers, Under 25 mins), sorting, and bookmarking.
- **Restaurant Menu & Reviews (`restaurant.html`)**: Veg-only toggle, menu search, category sidebar, official Veg/Non-Veg marks, interactive Add / `+/-` quantity steppers, cross-restaurant cart protection, promo code strip, and customer review submission.
- **Persistent Cart & Checkout (`checkout.html`)**: Guest cart in `localStorage` automatically synced to the backend upon login, saved delivery addresses + inline address creation, delivery partner tip selector, cooking instructions, promo coupon validation (`FUSION50`, `WELCOME100`, `FEAST20`, `FREEDEL`), and payment options (UPI, Card, FoodFusion Wallet, Cash on Delivery).
- **Live Order Tracking & History (`orders.html`)**: 5-stage live order tracker (`PLACED` → `CONFIRMED` → `PREPARING` → `OUT_FOR_DELIVERY` → `DELIVERED`), delivery partner details, status simulation button, cancellation with instant wallet refund, and one-click reorder.
- **User Profile & Wallet (`profile.html`)**: Profile editing, FoodFusion Wallet balance, address book management, and bookmarked restaurants.
- **Partner & Admin Portal (`admin.html`)**: Revenue & order KPIs, live order status management, restaurant creation & open/closed toggling, and menu dish CRUD.

## Demo Accounts

- **Customer**: `user@foodfusion.com` / `user123` (₹1,250 wallet balance)
- **Partner Admin**: `admin@foodfusion.com` / `admin123`

## Running Locally

Requires **Java 17+** and **Maven 3.8+**:

```bash
cd foodfusion
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

### Using MySQL Instead of H2
Create a MySQL database `foodfusion_db` (or let `createDatabaseIfNotExist=true` create it) and run:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```
