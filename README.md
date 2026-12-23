# FoundHive

A lost and found app any institution can use. An institution signs up, gets its own box and QR code, and staff log the items they find. Anyone can scan the QR code, browse the box, report what they've lost and claim an item by proving it's theirs.

| Part | Tech | Folder |
| --- | --- | --- |
| API | Java 25, Spring Boot 4.2, PostgreSQL | `backend/` |
| Mobile app | React Native (Expo), TypeScript | `mobile/` |
| Website and waitlist | Next.js 16, TypeScript | `website/` |
| Production setup | Docker image, Caddy, backups, deploy script, Prometheus | `ops/` |

## Run it (Windows PowerShell)

```powershell
cd C:\FoundHive
Copy-Item .env.example .env        # first time only, then fill in the values in .env
docker compose up -d               # PostgreSQL (2), Mailpit (5), SeaweedFS photos (9), Redis (13)

cd backend
.\mvnw.cmd test                    # run all tests
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Then open http://localhost:8080/api/v1/status in a browser.

The lessons, decision records and every command used in the course are in the FoundHive course doc (Commands and Decisions tabs).

## The phone app

```powershell
cd C:\FoundHive\mobile
npm install
npx expo start
```

See [mobile/README.md](mobile/README.md).

## Course

The lessons are in the "FoundHive course" document in Claude. Every big technical choice has a short record in the "Decisions" tab there.
