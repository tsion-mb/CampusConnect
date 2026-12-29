# Centralised database: assessment (nothing has been migrated)

## How it works today
- Each installation opens its own file, `database/campusconnect.db`, through JDBC (`DatabaseConnection`).
- SQL lives in `data/`. `AdminService` and `NavigationService` also use `DatabaseConnection`. Screens call repositories and services directly.
- Admin changes affect only that computer. **Nothing is shared or online.**

## Can it be added without rebuilding?
Yes. Screens, models, matching, calendar logic and routing can stay. The data layer would be replaced by an API client.

| Change | Where |
|---|---|
| Repository interfaces with two versions (local SQLite, remote API) | `data/`, `app/AppContext` |
| Sign-in returns a token; permissions are checked by the server | `service/AdminService`, `ui/MainFrame` |
| Loading, timeout and "server unavailable" states | screens that read data |
| New backend project | separate folder |

Shared on the server: information, locations, calendar, meals, questions, departments, contacts, paths, walking speed, administrator accounts and unanswered questions.
Kept on each computer: conversations and display settings, plus a read-only cache for offline use.

## Suitable technology
Java backend (Spring Boot, or Javalin for something smaller) with PostgreSQL. The desktop app uses Java's built-in `HttpClient`.

## Security required
HTTPS only; database password and token secret kept on the server, never in the app; hashed passwords; expiring tokens; role check on every write; server-side validation; rate limiting; backups. Stored student questions may contain personal details, so decide how long they are kept.

## Hosting, cost and upkeep
Needs a server or application platform, a PostgreSQL database and an HTTPS address. Some providers have free tiers with limits, and paid plans are usually billed monthly; check current prices before choosing. Someone must apply updates, monitor it, test backups and renew accounts.

## Recommendation: Option B, keep as future work
No hosting, institutional owner or budget has been identified, and a rushed public server would be a security risk. The SQLite version works and is honest about being local.

Suggested stages later: (1) repository interfaces; (2) read-only API for campus information; (3) sign-in and admin writes; (4) caching and failure handling; (5) deployment with SIT's permission.
