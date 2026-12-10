# Design

The FoundHive website (`website/`). The app's "Halftone Cyan" world, taken to page scale: white paper,
near-black display type, and saturated tiles that own whole regions in a bento grid.

## Colour

| Token | Hex | Job |
| --- | --- | --- |
| paper | #FFFFFF | Page ground |
| mist | #EEF6FF | Quiet tiles, fields, nav pill |
| cyan | #00A3D9 | Loud tiles, the waitlist block. Text on it is #04121C, never white (white fails contrast) |
| pink | #FF5CAE | Highlights: "This is mine", matches, pickup tile. Text on it is #2A0618 |
| navy | #0B3D91 | Ink-coloured tiles, selected states, step numbers |
| night | #08090C / #0F1218 | Primary buttons, footer, the safety strip |
| ice / sky | #D9FBFF / #47C6FF | Text and accents on dark tiles |
| ink / ink-2 | #0A1630 / #3A4A6B | Body and secondary text on light grounds |

Strategy: full palette. Each tile is one colour, edge to edge. No gradients.

## Type

- Display: Bricolage Grotesque 700–800, tight tracking (-0.02 to -0.035em), max 6rem.
- Text: Inter 400–600 (the app's font), 17px body.
- Numbers that matter (pickup codes, counts) use tabular figures.

## Shape and depth

- Tiles 24px radius, cards 14px, controls fully round.
- Elevation is a soft offset shadow, or a 1.5px inset line, never both.
- Halftone dots (the app's motif) appear only on cyan grounds, and as the QR code's modules.

## Components

- Pill nav on mist, dark "Join the waitlist" button.
- The stage: one cyan panel holding the QR poster and the working sample box it opens.
- How it works: text beside a mist panel holding one real app screen per step.
- Feature tiles: four, one colour each. Only the first carries a UI fragment; the rest are words.
- No decorative icons, floating shapes, stat tiles or photos of people.
- HalftoneQr: a real, scannable QR code with dot modules and solid finder squares.
- Form fields: mist fill, cyan focus ring, error text in #B0124C under the field.

## Motion

Almost none. Controls answer in 160ms (colour only). The page earns attention with type, colour and
the working sample box, not animation.

## Honesty rules

No invented customers, logos, prices or usage numbers. Demo content is labelled "Sample".
