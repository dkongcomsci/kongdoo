# KongdooTV — kongdoo (กรองดู)

แอป Android TV / Google TV สำหรับค้นหาและกรองหนัง ซีรีส์ และอนิเมะจากหลายแพลตฟอร์มสตรีมมิ่งในไทยไว้ในหน้าเดียว พร้อมกดเปิดดูในแอปหลักได้ทันทีด้วยรีโมตทีวี (D-pad)

## ฟีเจอร์หลัก

- **รวมคอนเทนต์จากหลายแพลตฟอร์ม**: Netflix, Prime Video, Disney+, HBO Max, Crunchyroll, iQIYI และ Bilibili (พร้อมลิงก์ตัวอย่างบน YouTube ในหน้ารายละเอียด)
- **แถบนำทางสำหรับทีวี (Left Navigation Rail)**: หน้าหลัก (Hero Banner + กำลังมาแรง / Top 10 / มาใหม่), Top 10, มาแรง, มาใหม่ และแยกตามแพลตฟอร์ม
- **กรองและเรียงลำดับ**: กรองตามหมวดหมู่ (ภาพยนตร์ / ซีรีส์ / อนิเมะ) และแพลตฟอร์ม เรียงได้ตาม มาใหม่ล่าสุด, คะแนน IMDb สูงสุด และยอดนิยม
- **เปิดดูในแอปหลักอัตโนมัติ (`AppLauncher`)**:
  - เปิด Deep Link ตรงไปยังเรื่องนั้นในแอป TV/มือถือที่ติดตั้งอยู่ (ดึงลิงก์จาก JustWatch / AniList / TMDB)
  - หากไม่มี Deep Link ที่รองรับ จะส่งคำค้นหาเข้าแอป หรือเปิดแอปโดยตรง
  - หากยังไม่ได้ติดตั้งแอป จะพาไปหน้า Play Store
- **รองรับโหมดออฟไลน์/ข้อมูลสำรอง**: มี `SampleCatalog` ในตัว แอปยังใช้งานได้แม้ไม่ใส่ API Key หรือไม่มีอินเทอร์เน็ต

## แหล่งข้อมูล (Data Sources)

| แหล่งข้อมูล | หน้าที่ | API Key |
| --- | --- | --- |
| **TMDB** | รายการหนัง/ซีรีส์, แพลตฟอร์มที่ฉาย, ข้อมูลตอนล่าสุด, ตัวอย่าง YouTube | ไม่บังคับ (`TMDB_API_KEY`) |
| **OMDb** | เติมคะแนน IMDb | ไม่บังคับ (`OMDB_API_KEY`) |
| **AniList GraphQL** | รายการอนิเมะและลิงก์แพลตฟอร์ม | ไม่ต้องใช้ |
| **JustWatch** | ดึง Deep Link ตรงไปยังแต่ละแพลตฟอร์ม | ไม่ต้องใช้ |
| **SampleCatalog** | ข้อมูลสำรองในเครื่องเมื่อไม่ตั้งค่า Key หรือโหลดไม่สำเร็จ | ไม่ต้องใช้ |

## สภาพแวดล้อมและเทคโนโลยี

- **Language / Build**: Kotlin 2.0.21, Android Gradle Plugin 8.7.3, JDK 17
- **Android SDK**: `minSdk 24` (Android 7.0) · `targetSdk 35` · `compileSdk 35`
- **Libraries**: AndroidX (`core-ktx`, `appcompat`, `recyclerview`), Kotlin Coroutines, Coil 2.7.0
- **Testing**: JUnit 4

## โครงสร้างโปรเจกต์

```text
app/src/main/java/com/dooraidee/tv/
├── data/       # API clients (TMDB, OMDb, AniList, JustWatch, YouTube), CatalogRepository, SampleCatalog
├── launcher/   # AppLauncher สำหรับเปิดแอปสตรีมมิ่ง / Deep Link / Play Store fallback
├── model/      # MediaItem, Platform, Category, SortMode
└── ui/         # MainActivity, DetailActivity, Adapters และ FocusUtils สำหรับ D-pad
```

## การตั้งค่าและบิลด์

1. คัดลอกไฟล์ตัวอย่างเพื่อสร้าง `local.properties` (ไฟล์นี้ถูก ignore ใน git):
   ```powershell
   Copy-Item local.properties.example local.properties
   ```
2. แก้ไข `local.properties` เพื่อระบุตำแหน่ง Android SDK และ API Key (ใส่หรือไม่ใส่ก็ได้):
   ```properties
   sdk.dir=C\:\\Users\\<YOUR_USER>\\AppData\\Local\\Android\\Sdk
   TMDB_API_KEY=
   OMDB_API_KEY=
   YOUTUBE_API_KEY=
   ```
3. บิลด์ APK:
   ```powershell
   # Debug APK
   .\gradlew.bat assembleDebug

   # Release APK (ปัจจุบัน sign ด้วย debug keystore)
   .\gradlew.bat assembleRelease
   ```
4. รัน Unit Tests:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```

## การติดตั้งและทดสอบบนทีวี / Emulator

### ติดตั้งลง Android TV ผ่าน Wi-Fi ADB
1. เปิด **Developer options** และ **USB debugging** บน Android TV:
   `Settings → System → About → Android TV OS build` (กด 7 ครั้ง) แล้วเปิด `Developer options → USB debugging`
2. ดู IP Address ของทีวีที่ `Settings → Network & Internet → [Wi-Fi]`
3. รันสคริปต์ติดตั้ง (เลือก release APK ให้อัตโนมัติ หากไม่มีจะใช้ debug APK):
   ```powershell
   .\install-tv.ps1 -TvIp 192.168.1.50
   # หรือระบุ port / APK เอง
   .\install-tv.ps1 -TvIp 192.168.1.50 -Port 5555 -ApkPath .\app\build\outputs\apk\release\app-release.apk
   ```
4. กด **อนุญาต (Allow)** บนหน้าจอทีวีเมื่อมีหน้าต่างขอสิทธิ์ ADB

### รันบน Android TV Emulator
หากสร้าง AVD ชื่อ `dooraidee_tv` ไว้แล้ว สามารถรัน:
```bat
launch-emulator.bat
```
การควบคุมบน Emulator: ปุ่มลูกศร = D-pad, `Enter` = OK, `Esc` = Back
