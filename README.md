# カレンダーウィジェット

ホーム画面に置ける月間カレンダーウィジェット。アプリに同梱した日本の祝日データと
ユーザー登録のオリジナル休日を色分け表示します。インターネット通信は行いません。
仕様は [SPEC.md](SPEC.md) を参照。

## 機能

- **ウィジェット (Jetpack Glance)**: 3x2 の月間カレンダー(今月表示)。タップで月カレンダー画面を開く
  - 日曜・祝日・オリジナル休日: 赤 `#D32F2F`、土曜: 青 `#1976D2`、平日: 濃グレー `#222222`
  - 今日: 背景 `#FFF59D` + 太字
  - 週の先頭は日曜始まり / 月曜始まりを設定で切り替え可能
- **月カレンダー画面 (`MonthViewActivity`)**: `＜` `＞` で月移動、年月タップで今月に戻る。祝日名も表示
- **祝日データ**: `assets/holidays.json` に同梱。年1回のアプリ更新で最新化する (通信・同期なし)
- **オリジナル休日管理**: 追加・一覧・削除。`filesDir/custom_holidays.json` に保存し、即座にウィジェットへ反映
- **自動再描画**: `DATE_CHANGED` / `TIMEZONE_CHANGED` の BroadcastReceiver + 毎日の保険ワーカー

## ビルド

前提: JDK 17、Android SDK (platform 35)、Gradle 8.9 (wrapper 同梱)。

```bash
./gradlew assembleDebug        # APK 生成
./gradlew testDebugUnitTest    # ユニットテスト
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## 祝日データの更新 (年次)

祝日データはアプリに同梱されているため、通信権限は不要です。
翌年分の祝日を反映するときは:

1. `app/src/main/assets/holidays.json` に翌年分の祝日を追記する
   (春分・秋分の日などは公式発表値で更新する)。
   ```json
   {
     "updated_at": "2026-12-01",
     "holidays": { "2026-01-01": "元日" }
   }
   ```
2. バージョンを上げて APK を再ビルドし、配布する。

## 構成

```
app/src/main/java/com/naosim/calendarwidget/
├── MainActivity.kt            # Compose アプリ本体 (2タブ)
├── MonthViewActivity.kt       # 月カレンダー画面
├── MainApplication.kt         # WorkManager スケジューリング
├── data/                      # モデル・マージロジック・リポジトリ・設定
├── receiver/DateChangeReceiver.kt
├── sync/WidgetRefreshWorker.kt  # 日次再描画
├── ui/                        # オリジナル休日管理 / 設定画面
└── widget/                    # Glance ウィジェット・更新ヘルパー
```
