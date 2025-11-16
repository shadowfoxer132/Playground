#!/usr/bin/env bash
set -e

echo "=== Xianxia RPG Android setup ==="

# Must be run from Android app project root (where app/ folder lives)
if [ ! -d "app/src/main" ]; then
  echo "ERROR: Run this in your Android project root (it must contain app/src/main/)."
  exit 1
fi

APP_ROOT="$(pwd)"
JAVA_DIR="$APP_ROOT/app/src/main/java/com/xianxia/rpg"
RES_LAYOUT="$APP_ROOT/app/src/main/res/layout"
MANIFEST="$APP_ROOT/app/src/main/AndroidManifest.xml"
GRADLE="$APP_ROOT/app/build.gradle.kts"

mkdir -p "$JAVA_DIR" "$RES_LAYOUT"

########################
# PlayerData.kt
########################
cat > "$JAVA_DIR/PlayerData.kt" << 'KOT'
package com.xianxia.rpg

object PlayerData {
    var qi: Int = 0
    var realm: String = "Mortal"

    fun reset() {
        qi = 0
        realm = "Mortal"
    }
}
KOT

########################
# GameEngine.kt
########################
cat > "$JAVA_DIR/GameEngine.kt" << 'KOT'
package com.xianxia.rpg

import kotlin.random.Random

object GameEngine {
    fun meditate(): Int {
        val gain = Random.nextInt(5, 15)
        PlayerData.qi += gain
        return gain
    }
}
KOT

########################
# SceneManager.kt
########################
cat > "$JAVA_DIR/SceneManager.kt" << 'KOT'
package com.xianxia.rpg

import kotlin.random.Random

object SceneManager {

    fun attemptBreakthrough(): String {
        if (PlayerData.qi < 100) {
            return "You need at least 100 Qi to attempt a breakthrough."
        }

        val roll = Random.nextInt(0, 100)

        return if (roll > 25) {
            PlayerData.realm = "Foundation Establishment"
            PlayerData.qi = 0
            "⚡ Success! You advanced to ${PlayerData.realm}."
        } else {
            PlayerData.qi = (PlayerData.qi * 0.5).toInt()
            "� Tribulation strikes! You fail and lose some Qi."
        }
    }
}
KOT

########################
# MainActivity.kt
########################
cat > "$JAVA_DIR/MainActivity.kt" << 'KOT'
package com.xianxia.rpg

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import com.xianxia.rpg.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.logText.text = "Welcome to Xianxia Cultivation RPG!"
        updateUi()

        binding.meditateButton.setOnClickListener {
            val gain = GameEngine.meditate()
            binding.logText.append("\n[Meditate] You gained $gain Qi.")
            updateUi()
        }

        binding.breakButton.setOnClickListener {
            val result = SceneManager.attemptBreakthrough()
            binding.logText.append("\n$result")
            updateUi()
        }

        binding.clearButton.setOnClickListener {
            PlayerData.reset()
            binding.logText.append("\nProgress reset. Start again, cultivator.")
            updateUi()
        }
    }

    private fun updateUi() {
        binding.qiText.text = "Qi: ${PlayerData.qi}"
        binding.realmText.text = "Realm: ${PlayerData.realm}"
    }
}
KOT

########################
# activity_main.xml
########################
cat > "$RES_LAYOUT/activity_main.xml" << 'XML'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:id="@+id/realmText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Realm: Mortal"
        android:textSize="20sp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/qiText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Qi: 0"
        android:textSize="18sp" />

    <TextView
        android:id="@+id/logText"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:textSize="16sp"
        android:paddingTop="12dp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:weightSum="3">

        <Button
            android:id="@+id/meditateButton"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="Meditate" />

        <Button
            android:id="@+id/breakButton"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="Breakthrough" />

        <Button
            android:id="@+id/clearButton"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="Reset" />
    </LinearLayout>

</LinearLayout>
XML

########################
# AndroidManifest.xml
########################
cat > "$MANIFEST" << 'XML'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.xianxia.rpg">

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="Xianxia RPG"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.MaterialComponents.DayNight.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>

</manifest>
XML

########################
# Enable viewBinding in build.gradle.kts
########################
if [ -f "$GRADLE" ] && ! grep -q "viewBinding" "$GRADLE"; then
  echo "Adding viewBinding to app/build.gradle.kts..."
  cat >> "$GRADLE" << 'GRAD'

android {
    buildFeatures {
        viewBinding = true
    }
}
GRAD
fi

echo "✅ Xianxia RPG files installed."
echo "Now: Sync Gradle in JStudio and press Run ▶ to launch your RPG."
