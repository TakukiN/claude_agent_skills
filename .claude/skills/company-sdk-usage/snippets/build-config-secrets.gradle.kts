/**
 * BuildConfig経由でシークレットを注入するパターン
 * build.gradle.kts のサンプル
 */

// ✅ 正しい例：local.properties からキーを読み込み BuildConfig に注入

import java.util.Properties

// local.properties を読み込む
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(localPropertiesFile.inputStream())
    }
}

android {
    // ...

    defaultConfig {
        // local.properties から読み込み、なければ空文字（CIでは環境変数から注入）
        buildConfigField(
            "String",
            "AUTH_API_KEY",
            "\"${localProperties.getProperty("auth.api.key", "")}\""
        )

        buildConfigField(
            "String",
            "ANALYTICS_KEY",
            "\"${localProperties.getProperty("analytics.key", "")}\""
        )
    }

    buildTypes {
        debug {
            // デバッグ用エンドポイント
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"https://api-staging.example.com\""
            )
        }

        release {
            // 本番用エンドポイント（環境変数から取得を推奨）
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${System.getenv("PROD_API_URL") ?: "https://api.example.com"}\""
            )
        }
    }
}

// ❌ NG例：直接ハードコード
/*
defaultConfig {
    buildConfigField("String", "API_KEY", "\"sk-1234567890\"")  // ❌ 禁止
}
*/
