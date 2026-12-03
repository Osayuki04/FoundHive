# FoundHive

A lost and found app any institution can use. An institution signs up, gets its own box and QR code, and staff log the items they find. Anyone can scan the QR code, browse the box, report what they've lost and claim an item by proving it's theirs.

| Part | Tech | Folder |
| --- | --- | --- |
| API | Java 25, Spring Boot 4.2, PostgreSQL | `backend/` |
| Mobile app | React Native (Expo), TypeScript | `mobile/` (from lesson 14) |

## Run it (Windows PowerShell)

```powershell
cd C:\FoundHive
Copy-Item .env.example .env        # first time only, then edit the password in .env
docker compose up -d               # start PostgreSQL (needed from lesson 2)

cd backend
.\mvnw.cmd test                    # run all tests
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Then open http://localhost:8080/api/v1/status in a browser.

## Course

The lessons, commands and decision records live in a separate course doc, not in this repository.
