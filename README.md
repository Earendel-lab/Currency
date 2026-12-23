<img width="1920" height="1536" alt="image 1" src="https://github.com/user-attachments/assets/121d97ac-b4c6-4665-b710-afa4fbbd5f8d" />



# 📱 **[Currency](https://curency.pages.dev/)**

> **Simple. Minimal. Precise.** A currency converter inspired by the structural aesthetics of **Nothing OS**, for Android and the web.

[<img height="80" alt="Get it on GitHub" src="./.github/assets/get-it-on-github.png" />](https://github.com/Earendel-lab/Currency/releases)

---

## **Key Features**

* **Searchable picker**: Hundreds of currencies with favourites, instant search.
* **Quick swap**: One tap reversal.
* **Display control**: Choose automatic, 0, 2 or 4 decimals and device, international or Indian digit grouping.
* **Live and offline**: Rates come from a live endpoint with a GitHub mirror fallback, and the last rates stay available offline.
* **Auto, light and dark themes**: Follows your system or stays where you set it.
* **Private**: No accounts, no tracking. Every setting stays on your device.

---

## **Web App**

The website at **[curency.pages.dev](https://curency.pages.dev/)** uses the same conversion logic as the Android app and installs as a PWA.


| Key | Action |
| --- | --- |
| `0-9` `.` | Type the amount |
| `Backspace` / `Delete` | Delete before or after the cursor |
| `←` `→` `Home` `End` | Move the cursor |
| `Esc` or `Ctrl+Backspace` | Clear the amount |
| `S` | Swap currencies |
| `F` / `T` | Pick the From or To currency |
| `Enter` or `Ctrl+C` | Copy the result |
| `Ctrl+V` | Paste an amount |
| `R` | Refresh rates |
| `Ctrl+,` | Open settings |

In the currency picker, type to search, use `↑` `↓` to move, `Enter` to choose and `Esc` to close.

---

## **Project Layout**

| Path | Purpose |
| --- | --- |
| `app/` | Android app, Kotlin and Jetpack Compose |
| `index.html`, `sw.js`, `manifest.json`, `fonts/`, `icon*.png` | The website |
| `functions/api/rates.js` | Cloudflare Pages function serving cached live rates |
| `rates.json`, `currencies.json` | Latest rates, refreshed hourly by GitHub Actions |

---

## **Technical Specs**

* **Android**: Kotlin, Jetpack Compose, DataStore, WorkManager. R8 optimised release builds.
* **Web**: Plain HTML, CSS and JavaScript 
* **Fonts**: Geist for text and NType 82 for numbers.
* **Rates**: [Open Exchange Rates](https://openexchangerates.org/)

---

## **Disclaimer**

* **Accuracy**: Rates are for informational purposes only.
* **Privacy**: The app and website do not collect any personal data.

---

### 📄 **License**

Currency is free software released under the **[GNU General Public License v3.0](./LICENSE)**. You can use, study, share and modify it, and any version you distribute must stay under the same license with its source available.

The Geist font is licensed under the SIL Open Font License. Exchange rate data is provided by Open Exchange Rates under [their terms](https://openexchangerates.org/terms).

## Star History

<a href="https://www.star-history.com/#Earendel-lab/Currency&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=Earendel-lab/Currency&type=date&theme=dark&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=Earendel-lab/Currency&type=date&legend=top-left" />
 </picture>
</a>
