# Ruinfall — itch.io Theme & Visual Configuration

Copy these exact values into itch.io's **Edit Theme** sidebar so the storefront matches `cover_630x500.png`, `banner_960x300.png`, and `bg_tile_256x256.png` seamlessly.

---

## 1. Color Palette (Edit Theme → Colors)

| itch.io Field | Exact Value | Purpose |
| :--- | :--- | :--- |
| **Background (`BG`)** | `#080a18` | Deep cavern void behind the tiled background image |
| **Page Background (`BG2`)** | `#12172e` *(or `rgba(18, 23, 46, 0.94)`)* | Dark indigo-slate content column with high text contrast |
| **Text** | `#e2eef8` | Crisp cool-white body copy (`~14:1` contrast on `#12172e`) |
| **Link / Accent** | `#4deeea` | Pickaxe & crystal cyan for links, headings, and highlights |
| **Button** | `#7c3aed` *(hover: `#29a34c`)* | Dark amethyst primary CTA (or `#29a34c` lush moss alternative) |
| **Button Text** | `#ffffff` | Clean white CTA label |
| **Border / Divider** | `#1c2342` | Subtle slate borders around tables and screenshots |

---

## 2. Font Pairing (Edit Theme → Fonts)

| Role | Recommended Font | Notes |
| :--- | :--- | :--- |
| **Header Font** | `Silkscreen` *(or `Press Start 2P`)* | Authentic crisp pixel-art headers matching the in-game HUD |
| **Body Font** | `Inter` *(or `Lato`)* | High legibility for features, stage descriptions, and controls |

---

## 3. Layout & Asset Upload Settings

- **Banner (`Upload Banner`):** Upload `publish/itch/assets/banner_960x300.png` (`960 × 300 px`).
  - Set **Banner Alignment** to `Center` and disable default text title overlay so the pixel-art `RUINFALL` logo is the clean hero header.
- **Cover Image (Edit Game → Cover Image):** Upload `publish/itch/assets/cover_630x500.png` (`630 × 500 px`).
  - In **Edit Theme → Layout**, keep **Show cover image on page** `Off` (since the wide banner is already at the top) so the cover shines in itch.io catalog cards without duplicating the title.
- **Background Image (`Upload Background`):** Upload `publish/itch/assets/bg_tile_256x256.png` (`256 × 256 px`).
  - **Repeat:** `Tile` (repeat X & Y)
  - **Scroll:** `Fixed` (or `Scroll` for classic parallax feel)
  - **Align:** `Top Left`
- **Screenshots:** Place in the **Right Sidebar** (standard 2-column itch.io game page layout) with 16:9 captures.
- **Optional Pixel Section Headers:** Upload `publish/itch/assets/section_headers/{about,features,controls,stages,credits}.png` (`480 × 48 px`) into the page editor above each section if you want graphical pixel dividers instead of plain `<h2>` headings.

---

## 4. Optional Custom CSS
If custom CSS is enabled on your itch.io account, paste the contents of [`custom.css`](custom.css) into **Edit Theme → Custom CSS**.
