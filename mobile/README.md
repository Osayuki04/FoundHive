# FoundHive mobile app

The phone app, made with Expo (React Native) and TypeScript. Built in lessons 14 to 18.

## Run it

```powershell
cd C:\FoundHive\mobile
npm install                         # first time only
Copy-Item .env.example .env.local   # first time only, then put your PC's address in it
npx expo start
```

Scan the QR code in the terminal with the **Expo Go** app on your phone. Your phone and PC must be on the same Wi-Fi, and the backend must be running (`.\mvnw.cmd spring-boot:run` in `backend`).

## Check it

```powershell
npm test               # the jest tests in __tests__
npm run typecheck      # TypeScript finds mistakes without running anything
```

## Where things are

| Folder | What's in it |
| --- | --- |
| `src/app/` | The screens. The file's path is the screen's address: `src/app/scan.tsx` is `/scan`. |
| `src/app/box/` | What the public see after scanning a poster (lessons 15 and 16). |
| `src/app/staff/` | Staff mode (lesson 17). |
| `src/api/` | The one place that talks to the server, and the shapes of its answers. |
| `src/auth/` | Who is signed in, kept in SecureStore. |
| `src/components/` | Buttons, fields and cards every screen uses. |
| `src/notifications/` | Push notifications (lesson 18). |
| `src/lib/` | Small helpers with no screen, easy to test. |
