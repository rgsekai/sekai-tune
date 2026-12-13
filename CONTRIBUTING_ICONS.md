# Community App Icon Guide

Thank you for contributing a launcher icon to **Sekai Tune**! You can submit an icon either by opening a **[Community App Icon issue](https://github.com/rgsekai/sekai-tune/issues/new?template=community_icon.yml)** or by opening a Pull Request directly.

[![Submit Community Icon](https://img.shields.io/badge/Submit_Community_Icon-Open_Issue_Template-2ea44f?style=for-the-badge&logo=github)](https://github.com/rgsekai/sekai-tune/issues/new?template=community_icon.yml)

---

## Design Rules

1. **Adaptive Icon Canvas (`108dp × 108dp`)**
   - **Background layer**: Full-bleed `108dp × 108dp` (or `1024 × 1024 px` PNG). **Do not** add rounded corners — Android launchers apply circle, squircle, or rounded-square masks automatically.
   - **Foreground layer**: `108dp × 108dp` (or `1024 × 1024 px` transparent PNG). Keep the main logo inside the center **`72dp × 72dp`** safe zone (`66%` of the canvas) so it is never clipped by any launcher mask.
   - **Preview drawable**: `108dp × 108dp` combined vector (or `512 × 512 px` / `1024 × 1024 px` square image without outer transparent padding) used inside the in-app icon chooser.
2. **Originality & Trademarks**
   - Use original artwork or Sekai Tune's music note motif.
   - Do **not** submit third-party trademarked logos (e.g., Spotify, YouTube Music, Apple Music, SoundCloud).
3. **License**
   - All submitted icons are distributed under **GPL-3.0** (matching the repository).

---

## Templates (Android VectorDrawable)

Replace `my_icon` with your snake_case icon ID (e.g., `sunset_glow`).

### 1. Background (`app/src/main/res/drawable/ic_my_icon_background.xml`)
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:startX="54"
                android:startY="0"
                android:endX="54"
                android:endY="108"
                android:type="linear">
                <item android:color="#FF242426" android:offset="0.0" />
                <item android:color="#FF050506" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
```

### 2. Foreground (`app/src/main/res/drawable/ic_my_icon_foreground.xml`)
Keep your paths centered within `(18, 18)` to `(90, 90)` (`72dp × 72dp` safe zone):
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Place centered glyph paths inside 18..90 safe zone -->
</vector>
```

### 3. Adaptive Icon XMLs
Create the same file in both:
- `app/src/main/res/mipmap-anydpi-v26/ic_my_icon.xml`
- `app/src/main/res/mipmap-anydpi/ic_my_icon.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_my_icon_background" />
    <foreground android:drawable="@drawable/ic_my_icon_foreground" />
    <monochrome android:drawable="@drawable/ic_my_icon_foreground" />
</adaptive-icon>
```

### 4. Register in `AndroidManifest.xml`
Add an `<activity-alias>` inside `<application>` in `app/src/main/AndroidManifest.xml`:
```xml
<activity-alias
    android:name="moe.rgsekai.sekaitune.launcher.MyIconAlias"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/ic_my_icon"
    android:label="@string/app_name"
    android:roundIcon="@mipmap/ic_my_icon"
    android:targetActivity=".MainActivity">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
        <category android:name="android.intent.category.APP_MUSIC" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>
    <meta-data
        android:name="android.app.shortcuts"
        android:resource="@xml/shortcuts" />
</activity-alias>
```

### 5. Register in `AppIconRepository.kt`
Add your `AppIcon` entry in `app/src/main/kotlin/moe/rgsekai/sekaitune/appicon/AppIconRepository.kt`:
```kotlin
add(
    AppIcon(
        id = "my_icon",
        name = "My Icon",
        author = "Your Name",
        githubAuthorUrl = "https://github.com/yourhandle",
        previewDrawableResId = R.drawable.ic_my_icon,
        aliasClassName = "${context.packageName}.launcher.MyIconAlias",
        isDefault = false,
    ),
)
```
