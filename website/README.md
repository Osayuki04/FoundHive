# FoundHive website

The marketing site with the waitlist. Next.js 16, App Router, plain CSS.

```powershell
cd C:\FoundHive\website
Copy-Item .env.example .env.local   # first time only
npm install
npm run dev                          # http://localhost:3000
```

The waitlist form posts (from the Next.js server, not the browser) to the backend's
`POST /api/v1/public/waitlist`, so run the backend too. Sign-ups land in the `waitlist_signups` table.

| Setting | What it is |
| --- | --- |
| `FOUNDHIVE_API_URL` | Where the API runs. Default `http://localhost:8080` |
| `NEXT_PUBLIC_SITE_URL` | This site's address. The sample poster's QR code points here |

Photos in `public/images` are AI-generated illustrations; prompts are in `public/images/CREDITS.md`.
Design rules are in `../DESIGN.md`.
