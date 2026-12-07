# Namoz va Zikr — Senior Arxitekturali Android Ilova (v2.0)

Ushbu loyiha **Clean Architecture + MVVM (`ViewModel` + `StateFlow`)** asosida 0 dan qayta yozilgan.

## Asosiy yangiliklar (v2.0)
- **MVVM + `MainViewModel`:** Barcha hisob-kitoblar va DataStore oqimlari UI dan ajratilgan.
- **Aniq chegaraviy taymer (`PrayerTimerService`):** Namoz vaqti almashadigan soniyada va 15 daqiqa qolgan chegarada kechikishsiz yangilanadi.
- **Oylarni almashtirish:** Kalendar sahifasida `<` va `>` tugmalari orqali o‘tgan va kelgusi oylarni ko‘rish mumkin.
- **Unit Testlar (`PrayerCalculatorTest.kt`):** Hanafiy vaqtlari, 00:00 dan keyingi Xufton va Quyosh–Peshin oralig‘i avtomatik testlar bilan tekshiriladi.

## APK yig‘ish
1. **GitHub Actions (bepul, Android Studio shart emas):** Fayllarni GitHub repository'ga yuklang → **Actions → Build & Test Android APK** avtomatik ravishda unit testlarni tekshirib, `.apk` faylni yig‘ib beradi.
2. **Android Studio:** Papkani ochib `Build → Build APK(s)` ni bosing.
