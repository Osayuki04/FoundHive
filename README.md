# FoundHive

A lost and found app any institution can use. An institution signs up, gets its own box and QR code, and staff log the items they find. Anyone can scan the QR code, browse the box, report what they've lost and claim an item by proving it's theirs.

| Part | Tech | Folder |
| --- | --- | --- |
| API | Java 25, Spring Boot 4.2, PostgreSQL | `backend/` |
| Mobile app | React Native (Expo), TypeScript | `mobile/` (from lesson 14) |
| Course notes | One file per lesson, plus decision records | `docs/` |

## Run it (Windows PowerShell)

```powershell
cd C:\FoundHive
Copy-Item .env.example .env        # first time only, then edit the password in .env
docker compose up -d               # start PostgreSQL (lesson 2) and Mailpit (lesson 5)

cd backend
.\mvnw.cmd test                    # run all tests
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Then open http://localhost:8080/api/v1/status in a browser.

Every command used in the course is in [docs/commands.md](docs/commands.md).

## Course

1. [Lesson 0: Tools and the big picture](docs/lessons/lesson-00-setup.md)
2. [Lesson 1: Hello Spring Boot](docs/lessons/lesson-01-hello-spring-boot.md)

The full plan is in [docs/course-plan.md](docs/course-plan.md). Every big technical choice has a short record in [docs/decisions/](docs/decisions/).
