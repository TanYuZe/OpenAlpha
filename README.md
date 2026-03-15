# OpenAlpha — Stock Research & Portfolio Analysis Platform

A production-grade Spring Boot 3.2.3 REST API providing real-time stock data, AI-powered analysis, DCF valuation, and portfolio management backed by Yahoo Finance.

---

## Prerequisites
 
| Tool        | Version    |
|-------------|------------|
| Java        | 21+        |
| Maven       | 3.9+       |
| PostgreSQL  | 14+        |

---

## Database Setup

```bash
# Connect to PostgreSQL as superuser
psql -U postgres

# Create database and user
CREATE DATABASE openalpha;
\q

# The schema is applied automatically on startup via schema.sql
# (spring.sql.init.mode=always in application.properties)
```

If your PostgreSQL credentials differ from the defaults, update `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/openalpha
spring.datasource.username=postgres
spring.datasource.password=password
```

---

## How to Run

```bash
# Clone / enter project directory
cd openalpha

# Build and run
mvn spring-boot:run

# Or build a fat JAR and run it
mvn clean package -DskipTests
java -jar target/openalpha-1.0.0.jar
```

The server starts on **http://localhost:8080**.

---

## Subscription Tiers

| Feature                        | FREE | PRO | ENTERPRISE |
|-------------------------------|------|-----|------------|
| Stock quotes (`/stocks`)       | Yes  | Yes | Yes        |
| Financial statements           | Yes  | Yes | Yes        |
| Stock comparison (`/compare`)  | Yes  | Yes | Yes        |
| Portfolio management           | Max 1| Unlimited | Unlimited |
| AI Analysis (`/ai/analyze`)    | No   | Yes | Yes        |
| DCF Valuation (`/valuation/dcf`)| No  | Yes | Yes        |

---

## API Endpoints & Example curl Commands

All authenticated endpoints require the `Authorization: Bearer <token>` header.

### Authentication

#### Register a new account
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"securepass123"}'
```

**Response (201 Created):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "email": "user@example.com",
  "subscriptionTier": "FREE",
  "expiresIn": 86400000
}
```

#### Login
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"securepass123"}'
```

**Response (200 OK):** same shape as register.

---

### Stock Data (public, authentication required)

#### Get real-time stock quote
```bash
curl -X GET http://localhost:8080/stocks/AAPL \
  -H "Authorization: Bearer <token>"
```

**Response (200 OK):**
```json
{
  "ticker": "AAPL",
  "companyName": "Apple Inc.",
  "currentPrice": 189.30,
  "previousClose": 187.15,
  "priceChange": 2.15,
  "priceChangePercent": 1.15,
  "marketCap": 2950000000000,
  "peRatio": 30.2,
  "forwardPE": 27.5,
  "revenueGrowth": 0.062,
  "profitMargin": 0.253,
  "dividendYield": 0.0055,
  "volume": 52300000,
  "fiftyTwoWeekHigh": 199.62,
  "fiftyTwoWeekLow": 164.08
}
```

#### Get historical financials
```bash
curl -X GET http://localhost:8080/stocks/AAPL/financials \
  -H "Authorization: Bearer <token>"
```

---

### Stock Comparison (authenticated)

#### Compare up to 5 stocks side-by-side
```bash
curl -X GET "http://localhost:8080/compare/?tickers=AAPL&tickers=MSFT&tickers=GOOGL" \
  -H "Authorization: Bearer <token>"
```

**Response (200 OK):** array of StockDataDto objects.

---

### Portfolio Management (authenticated)

#### Create a portfolio
```bash
curl -X POST http://localhost:8080/portfolio/create \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"My Tech Portfolio"}'
```

**Response (201 Created):**
```json
{
  "id": 1,
  "name": "My Tech Portfolio",
  "createdAt": "2026-03-10T09:00:00",
  "holdings": [],
  "totalValue": 0.0,
  "totalGainLoss": 0.0,
  "totalGainLossPercent": null
}
```

> **FREE tier limit:** maximum 1 portfolio. Upgrade to PRO for unlimited portfolios.

#### Add a stock holding to a portfolio
```bash
curl -X POST http://localhost:8080/portfolio/1/add-stock \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"ticker":"AAPL","shares":10,"purchasePrice":175.50}'
```

#### Get a specific portfolio (with live prices)
```bash
curl -X GET http://localhost:8080/portfolio/1 \
  -H "Authorization: Bearer <token>"
```

#### Get all portfolios
```bash
curl -X GET http://localhost:8080/portfolio/ \
  -H "Authorization: Bearer <token>"
```

---

### AI Stock Analysis (PRO / ENTERPRISE only)

```bash
curl -X POST http://localhost:8080/ai/analyze/AAPL \
  -H "Authorization: Bearer <token>"
```

**Response (200 OK):**
```json
{
  "ticker": "AAPL",
  "growthScore": 6,
  "profitabilityScore": 9,
  "valuationScore": 5,
  "overallScore": 7,
  "summary": "AAPL presents solid fundamentals with an overall score of 7/10...",
  "recommendation": "BUY — Good fundamentals with reasonable valuation.",
  "strengths": [
    "High profit margin of 25.3% indicates efficient cost management and pricing power"
  ],
  "weaknesses": [
    "Valuation premium leaves limited margin of safety for new investors"
  ]
}
```

---

### DCF Valuation (PRO / ENTERPRISE only)

```bash
curl -X POST http://localhost:8080/valuation/dcf \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "ticker": "AAPL",
    "revenueGrowthRate": 0.08,
    "discountRate": 0.10,
    "terminalGrowthRate": 0.03,
    "forecastYears": 10,
    "freeCashFlowOverride": null
  }'
```

**Response (200 OK):**
```json
{
  "ticker": "AAPL",
  "intrinsicValue": 172.40,
  "currentPrice": 189.30,
  "marginOfSafety": -0.098,
  "verdict": "FAIRLY_VALUED",
  "projections": [
    {"year": 1, "projectedFCF": 108000000000.0, "discountedFCF": 98181818181.8},
    {"year": 2, "projectedFCF": 116640000000.0, "discountedFCF": 96396694215.0}
  ]
}
```

**DCF Verdict rules:**
- `marginOfSafety > 20%` → **UNDERVALUED**
- `-10% to 20%` → **FAIRLY_VALUED**
- `< -10%` → **OVERVALUED**

---

## Error Responses

All errors follow a consistent shape:

```json
{
  "status": 402,
  "message": "This feature requires a PRO subscription. Your current plan is FREE. Please upgrade to continue.",
  "path": "/ai/analyze/AAPL",
  "timestamp": "2026-03-10T09:15:30"
}
```

| HTTP Status | Scenario                                      |
|-------------|-----------------------------------------------|
| 400         | Validation error (invalid request body)        |
| 401         | Invalid or missing JWT token                  |
| 402         | Subscription tier too low for this feature    |
| 403         | Access to a resource owned by another user    |
| 404         | Resource (user, portfolio) not found          |
| 409         | Email already registered                      |
| 503         | Yahoo Finance data unavailable                |

---

## Project Structure

```
src/main/java/com/openalpha/
├── OpenAlphaApplication.java
├── config/
│   ├── AppConfig.java               # RestTemplate, ObjectMapper beans
│   ├── RequiresSubscription.java    # Custom annotation
│   ├── SecurityConfig.java          # Spring Security 6.x filter chain
│   └── SubscriptionAspect.java      # AOP enforcement of subscription tiers
├── controllers/
│   ├── AiAnalysisController.java
│   ├── AuthController.java
│   ├── ComparisonController.java
│   ├── PortfolioController.java
│   ├── StockController.java
│   └── ValuationController.java
├── dto/                             # Java 21 records
├── exception/                       # Exception hierarchy + GlobalExceptionHandler
├── models/                          # JPA entities + SubscriptionTier enum
├── repositories/                    # Spring Data JPA interfaces
├── security/
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationFilter.java
│   └── JwtTokenProvider.java        # JJWT 0.12.3
└── services/
    ├── AiAnalysisService.java       # Rule-based scoring engine
    ├── AuthService.java
    ├── DcfValuationService.java     # DCF model
    ├── PortfolioService.java
    ├── StockDataService.java
    └── YahooFinanceClient.java      # Yahoo Finance unofficial API client
```

---

## Configuration Reference

| Property                          | Default              | Description                              |
|-----------------------------------|----------------------|------------------------------------------|
| `app.jwt.secret`                  | (hex string)         | HMAC-SHA signing key for JWTs            |
| `app.jwt.expiration`              | `86400000` (24h ms)  | JWT token validity in milliseconds       |
| `app.yahoo.finance.base-url`      | Yahoo Finance URL    | Base URL for Yahoo Finance API calls     |
| `app.yahoo.finance.timeout`       | `10000` (10s)        | HTTP connect and read timeout in ms      |
| `spring.jpa.hibernate.ddl-auto`   | `validate`           | Set to `create` for fresh setup          |

---

## Notes

- **Yahoo Finance rate limits:** The unofficial API may return 429 errors under heavy load. Consider adding `spring-boot-starter-cache` with a 15-minute TTL on `YahooFinanceClient.fetchQuoteData()`.
- **CORS:** Currently allows all origins (`*`). Restrict `setAllowedOriginPatterns` in `SecurityConfig` for production deployments.
- **JWT secret rotation:** Replace the default secret in `application.properties` or inject via environment variable: `APP_JWT_SECRET=your-secret`.
- **Password hashing:** BCrypt with default strength (10 rounds).
