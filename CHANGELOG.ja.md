# 更新履歴

**日本語** · [简体中文](CHANGELOG.md) · [繁體中文](CHANGELOG.zh-TW.md) · [English](CHANGELOG.en.md) · [한국어](CHANGELOG.ko.md)

バージョン規則：セマンティックバージョニング、`versionCode = 主*10000 + 副*100 + 修`（0.4.0 → 400）。
各タグに GitHub Release があり、`VOICEVOX-WEAR-<version>-arm64-v8a.apk` を添付しています。

## 0.5.0 — 2026-12-17

UI 言語を 5 言語に拡張し、ドキュメントと Wiki に揃えました。

**追加**

- UI に **繁體中文** と **한국어** を追加：設定 → 言語 が 6 項目（システム / 简体中文 / 繁體中文 / English / 日本語 / 한국어）
- `values-zh-rTW` と `values-ko` を新設。104 キーすべて 5 言語で揃い、英語にフォールバックする項目はありません
- `Locales` に `TW`（`Locale.TRADITIONAL_CHINESE`）と `KO`（`Locale.KOREAN`）を追加。Application と Activity が同じ `wrap()` を通るので、フォアグラウンドサービスの通知文言も追従します
- `resourceConfigurations` を `[zh, zh-rTW, ja, en, ko]` に拡張。uikit が持つ他の言語資源は引き続き削除

**補足**

- 繁体は OpenCC（`s2twp`）による簡体からの機械変換。用語は Wiki と一致（設定 / 音源 / 說話）
- 韓国語は人手翻訳。ずんだもん、VOICEVOX などの固有名詞は原文のまま
- 端末の言語が `zh-TW` または `ko` なら、インストール直後からその言語で表示されます
- パッケージは 86.4 MiB（+10 KB）、`0.vvm` は引き続き `Stored`

**既知の制限**

- 言語切替は今も Activity の再生成で行います
- システム TTS の言語報告は ja / zh / en のまま。音源は日本語モデルのみで、韓国語を報告すると他アプリから読めないテキストが渡されます

## 0.4.0 — 2026-12-17

前回の要望リストから「さらなる容量削減」以外をすべて実装。

**追加**

- 定型フレーズのチップ：最初の画面に 4 つ、押すと読む、長押しで編集、最大 6 件（`PhrasesActivity`）
- 音声入力：システムの音声認識を呼び、結果をそのまま読み上げ（認識アプリが無ければ案内のみ）
- 共有読み上げ：`ACTION_SEND` / `ACTION_PROCESS_TEXT` で受け取ると即読み上げ
- WAV 書き出し：「話す」長押しで `Music/VOICEVOX/` に保存（Android 10+ は MediaStore、権限不要）
- 遅延読み上げ：10 / 30 / 60 分後。`AlarmManager` + フォアグラウンドサービス、正確なアラームが無ければ自動で縮退
- ユーザー辞書：片仮名読みを固定。保存前に core で検証し、`Engine.applyUserDict` で再起動なしに反映
- ローカル音源の取り込み：SAF で `.vvm` を選び、音源ディレクトリへコピーして即時ロード
- 省電力モード：単一スレッド + 16 kHz（次回起動で有効）
- 8 MB `LruCache`：キーは styleId / 速度 / 音高 / 抑揚 / サンプルレート / 変換後テキスト

**構造**

- 新パッケージ `alarm/`（Scheduler / Receiver / SpeakAlarmService）
- 新クラス：`ui/PhrasesActivity`、`ui/DictionaryActivity`、`audio/Exporter`、`engine/UserDictStore`
- `Engine` がキャッシュ・サンプルレート・スレッド数・ユーザー辞書・`lastWav` を持つように

**権限**

- `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`、`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM` を追加
- `RECORD_AUDIO` は要求しません（録音は認識アプリ側）

**サイズ**：86 MiB / 90.5 MB（0.3.0 と同じ）

**未実装（既知）**：Wear Tile（AndroidX 移行が必要、[ADR-0007](docs/DECISIONS.md)）、これ以上の容量削減（対象外）

## 0.3.0 — 2026-12-16

- 丸画面の余白最適化（縁で文字が切れない）
- 動的カラー（Android 12+、オン・オフ可）
- ダークモード：自動 / ライト / ダーク。手動ダーク時はウィンドウ背景を補正
- UI 言語：システム / 簡体中文 / English / 日本語。切り替えでアクティビティ再生成
- 画面形状（自動 / 円 / 四角）とチン余白
- 3 画面すべてでリューズ回転スクロール
- `ui/BaseActivity`（ロケール適用＋背景色）と `Locales` を追加、`WearApp.attachBaseContext` も同様に適用

## 0.2.0 — 2026-12-16

**修正**

- **起動時クラッシュ**：`UikitProgressBar` は引数 1 つのコンストラクタしか持たず、XML に置くと `setContentView` が `InflateException` を投げる。コードで生成して wheel に追加する形に変更し、`buildUi()` を `try/catch` で包んで `showFallback` を表示

**追加**

- クロスリンガル：スマホ版 `ZhJa` を移植（cn2kana 音節表＋pypinyin 単字 2.7 万＋語句 3.6 万）。`Engine.synthesize` 内に一箇所だけ接続し、UI とシステム TTS が共有
- アプリ名を `VOICEVOX WEAR` に変更、アイコンを公式の緑地に白 V へ

## 0.1.1 — 2026-12-16

**修正**

- style 一覧が空：0.17.1 の type は `TALK` ではなく `STREAMING_TALK` のため、`== TALK` の絞り込みで全消しになっていた。`SING` / `SINGING_TEACHER` / `FRAME_DECODE` を除く方式へ

**変更**

- `0.vvm` の 10 スタイル（4 キャラ）を全表示、キャラ単位でまとめ styleId 昇順
- 「他の内蔵キャラを表示」スイッチを削除

## 0.1.0 — 2026-12-16

初版。

- 端末内でのテキスト→音声（VOICEVOX CORE 0.17.1 + voicevox_onnxruntime 1.17.3）
- 同梱 `wear-uikit` による UI（丸画面余白、スクロール拡大、リューズ回転）
- `0.vvm` と Open JTalk 辞書を内蔵、初回起動で `filesDir` に展開
- 速度 / 音高 / 抑揚の 3 パラメータ
- 音源のオンラインダウンロード（`VOICEVOX/voicevox_vvm` のリリース、`s*.vvm` は除外）
- システム TTS エンジンとして ja / zh / en を報告
- 直近 12 件の履歴を保存
