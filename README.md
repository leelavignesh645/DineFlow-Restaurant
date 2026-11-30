# DineFlow – full project (v2)

React + Spring Boot + MySQL restaurant ordering system.

## Features
**Customer** – register/login (JWT), **Google sign-in**, **email verification**, **forgot / reset / change password**,
menu search + veg filter + category + price sort, cart, favourites, coupons (WELCOME50, FIRSTORDER, BIRYANI10, WEEKEND25),
delivery or takeaway, **Cash on Delivery or online payment with Razorpay**, order tracking, cancel eligible orders,
**PDF invoices**, **dish reviews & ratings** (verified purchase, edit/delete), **in-app notifications** (bell) + emails,
**AI assistant** (chat bubble), light/dark mode + accent colours.

**Admin** – dashboard, order management, food & category CRUD, coupons, customers (block/unblock),
**inventory** (stock, low-stock alerts, movement history), **reports with Excel/PDF export**
(daily/weekly/monthly sales, orders, customers, best sellers, inventory).

**Super Admin** – everything above + create/delete admin accounts.

**Engineering** – BCrypt, JWT, role-based access, validation, CORS, rate limiting (login, register, reset, AI chat),
Razorpay signature verification on the backend + webhook, **caching (in-memory, or Redis)**,
unit tests (JUnit 5 + Mockito) and frontend tests (Vitest + React Testing Library), Swagger UI.

## Run it
Requirements: **JDK 17 or newer** (Lombok is already upgraded in `pom.xml` for JDK 25/26; JDK 21 is the safest choice), Maven 3.9+, Node 18+, MySQL 8 (or Docker).

1. **Secrets**: copy `.env.example` to `.env` (project root) and fill in `DB_PASSWORD` and `JWT_SECRET`. `.env` is git-ignored.
   Database: install MySQL, or run `docker compose up -d` here (it uses the same `DB_PASSWORD`).
2. Backend: `cd backend` → `mvn spring-boot:run` (http://localhost:8080 · Swagger: /swagger-ui.html)
3. Frontend: `cd frontend` → `npm install` → `npm run dev` (http://localhost:5173)

Upgrading from the first zip? Your existing database keeps working – new tables/columns are added automatically.

Staff accounts: on the first start the backend creates an admin and a super admin. Set `SEED_ADMIN_PASSWORD` / `SEED_SUPERADMIN_PASSWORD` in `.env`, or leave them empty and a random password is printed once in the backend console. Customers register on the site.

## Optional services (everything works without them)
| Feature | What happens without setup | How to enable (environment variables) |
|---|---|---|
| Emails (verification, reset, order mails) | The email text is **printed in the backend console** (copy the link from there) | `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` (Gmail: smtp.gmail.com, 587, app password), `MAIL_FROM` |
| Razorpay | "Pay online" shows a friendly "not configured" message; COD works | `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` – use **test keys** from the Razorpay dashboard (test card/UPI details are in their docs). Optional webhook: `RAZORPAY_WEBHOOK_SECRET` + point Razorpay's webhook to `https://YOUR-PUBLIC-URL/api/payments/razorpay/webhook` (events `payment.captured` / `order.paid`) |
| Google login | Button hidden | Create an OAuth **Web client ID** in Google Cloud Console (authorised JS origin `http://localhost:5173`). Set `GOOGLE_CLIENT_ID` for the backend **and** `VITE_GOOGLE_CLIENT_ID` in `frontend/.env` (see `.env.example`) |
| AI assistant | **Basic mode** (rule-based answers from real menu/offer/order data) | `ANTHROPIC_API_KEY` (optional `AI_MODEL`, default `claude-sonnet-5-5`) |
| Redis cache | In-memory cache | Start Redis (`docker compose up -d`) and set `CACHE_TYPE=redis` |
| Force verified email before ordering | Off | `REQUIRE_EMAIL_VERIFICATION=true` |

Payments run in **test mode only**: the backend refuses `rzp_live_` keys unless `RAZORPAY_ALLOW_LIVE=true`.
Before deploying: set `JWT_SECRET` (40+ random chars), DB credentials and `FRONTEND_URL` as environment variables on your host.

## Dish photos
Admin → Foods → choose a photo (JPG/PNG/WebP/GIF, up to 5 MB) when adding or editing a dish, or paste an image link.
Uploads are saved in the `uploads/` folder next to where the backend runs (change with `UPLOAD_DIR`) and served at `/uploads/...`.
Back up that folder with your database, and keep it on a persistent volume when you deploy. Free photo sources: Unsplash, Pexels.

## Deploying
Backend: `backend/Dockerfile` (needs a MySQL database and the environment variables below).
Frontend: `npm run build` creates `frontend/dist`; on Vercel, edit `frontend/vercel.json` and replace `YOUR-BACKEND-URL`
with your backend address. That file forwards `/api` and `/uploads` to the backend and makes page refreshes work.

Backend environment variables for production:
`DB_USER`, `DB_PASSWORD`, `SPRING_DATASOURCE_URL` (JDBC URL of your MySQL), `JWT_SECRET` (32+ random characters),
`CORS_ORIGINS` (your frontend address, e.g. https://dineflow.vercel.app), `FRONTEND_URL` (same address, used in emails),
and the optional ones from the table above (mail, Razorpay, Google, AI key). Keep the `uploads/` folder on a persistent disk.

## Tests
```
cd backend  && mvn test        # pricing/coupon rules, auth, JWT, Razorpay signature checks
cd frontend && npm test        # api helper + login page
```

## How the new pieces work
- **Online payment**: placing an order with "Pay online" creates the order as *awaiting payment* (hidden from the kitchen) →
  Razorpay Checkout opens → the browser sends the payment result → **the server verifies the HMAC signature** → order becomes
  confirmed and staff are notified. Unpaid orders can be paid later from *My Orders*. Refunds for paid online orders are manual.
- **Reviews**: only customers whose order containing the dish was **delivered** can review it. Average rating is stored on the dish.
- **Notifications**: stored in the database; the bell polls every 15 s (switch to WebSocket/SSE later if needed).
- **Google login**: the browser gets a Google ID token; the backend verifies it with Google and issues our own JWT.

## Not included (ideas for later)
Playwright end-to-end tests, Testcontainers, loyalty points, delivery-partner tracking, automatic stock deduction from recipes,
Docker images for the app itself, CI/CD pipeline, WebSocket real-time updates, multi-language UI.
