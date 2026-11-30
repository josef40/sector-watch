# 📊 Sector Watch

A Spring Boot app that tracks the daily price action of the 11 major sectors.

## 🧬 Architecture
* **Frontend:** HTML, CSS, JavaScript
* **Backend:** Spring Boot 4.1.2
* **Database:** PostgreSQL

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
1. Create a PostgreSQL database called `sectorwatch` and get an API key from [Twelve Data](https://twelvedata.com).
2. Create a `.env` file in the root folder and add your credentials:
   ```env
   TWELVEDATA_API_KEY=your_api_key
   DB_USER=your_username
   DB_PASSWORD=your_password
   ```
2. Run `App.java`
3. Open **http://localhost:8080**
