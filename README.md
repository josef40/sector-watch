# 📊 Sector Watch

A Spring Boot app that tracks the daily price action of the 11 major sectors.

## 🧬 Architecture
* **Frontend:** HTML, CSS, JavaScript
* **Backend:** Spring Boot 4.1.2

## 🔧 Prerequisites
* `JDK 25+`
* `Maven 3.x`

## 📐 Project Structure
```
sector-watch/
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── josef/
        │           └── sectorwatch/
        │               ├── controller/
        │               │   └── AppController.java
        │               ├── model/
        │               │   ├── DailyClose.java
        │               │   └── PriceRow.java
        │               ├── repository/
        │               │   └── DailyCloseRepository.java
        │               ├── service/
        │               │   └── AppService.java
        │               └── App.java
        └── resources/
            └── static/
                ├── index.html
                ├── script.js
                └── style.css
```

## 🚀 Getting Started
1. Run `App.java`
2. Open **http://localhost:8080**