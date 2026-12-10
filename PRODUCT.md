# Product

<!-- impeccable:product-schema 1 -->

## Platform

web (marketing site, `website/`); the product itself is a native app (`mobile/`, Expo) plus API (`backend/`).

## Stack

Website: Next.js 16 (App Router, TypeScript, plain CSS). Chosen by the user.

## Users

Primary: people who run a lost-property desk at an institution (university libraries, schools, gyms, hotels, venues, transport hubs, offices). They log found items, answer "has anyone handed in…?" all day, and need to give things back to the right person.
Secondary: visitors who lost something there and want to check, claim and collect it.

## Product Purpose

FoundHive turns an institution's lost-property box into a public, searchable "box" reachable by one QR code or a short box code. Staff log items with photos; visitors browse, report what they lost, and claim items by proving ownership; staff review claims and hand items over against a pickup code and photo ID. Success: more items go home, fewer desk enquiries.

## Positioning

One QR code per institution opens its live box to anyone, without an account; ownership is proven against private details staff never publish (hidden markings, contents), and hand-over is gated by a six-digit pickup code plus ID.

## Capabilities and Constraints

Confirmed in code: institution sign-up with owner email verification; staff invitations and roles; multiple desks; item categories, photos, statuses (held, overdue, claimed, returned, donated, disposed) with an audit trail and nightly overdue job; public box with QR posters and box codes; public institution directory and search; visitor sign-in by emailed code; lost reports with automatic matching to found items; claims with staff approve/reject, contested claims, six-digit pickup codes; push notifications; rate limiting; claimants can download and delete their data; tenant isolation per institution.
Not decided: pricing, launch date, hosting domain.

## Brand Commitments

Name: FoundHive. App palettes (mobile/mobiledesign): light "Halftone Cyan" #FFFFFF, #EEF6FF, #FF5CAE, #00A3D9, #0B3D91; dark "Night Halftone" #D9FBFF, #47C6FF, #1F3FFF, #0F1218, #08090C. App font Inter. Halftone dot motif. User-supplied website references: bold bento-grid SaaS pages (huge heavy sans headline, floating tiles, colourful cards, stat tiles).

## Evidence on Hand

No customers, testimonials, logos, usage numbers or prices exist. Never invent them. Demo content (sample institution "Riverside University Library", sample items) must be labelled as sample. Generated photography in website/public/images (Figma AI, prompts recorded in website/public/images/CREDITS.md).

## Product Principles

1. Getting things back to people beats logging them.
2. Public enough to find, private enough to prove.
3. No account needed to look.
4. Staff time is the scarce resource.
