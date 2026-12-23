# Sample data

`seed-demo.mjs` signs up six made-up places and adds found items with photos, through the API.
It reads the owners' confirmation emails from Mailpit, so it is for development servers only.

```sh
node scripts/seed/seed-demo.mjs                        # http://localhost:8080
API=http://localhost:8095 node scripts/seed/seed-demo.mjs
```

Run it again any time: places that already have items are skipped. The server allows a few
sign-ups an hour, so a place may say "run again later".

`photos/` holds the item photos, generated with Figma's AI image tool for FoundHive. Phones,
documents and jewellery keep their photos private, as the app requires.
