# VOICEVOX WEAR

**日本語** · [简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [한국어](README.ko.md)

📖 手順書は [Wiki](https://github.com/styisme/VoicevoxWear/wiki) にあります：インストール、使い方、音源、設定、ビルド、FAQ。中国語・英語・日本語・韓国語の 5 言語。

VOICEVOX の **Wear OS 向けオフライン音声合成**アプリ。スマホ版 [VoicevoxAndroid](https://github.com/styisme/VoicevoxAndroid) の「文字 → 音声」の経路を丸い時計画面へ移植したもので、UI は自作の [wear-uikit](https://github.com/styisme/wear-uikit) の上に載っています。

[![release](https://img.shields.io/github/v/release/styisme/VoicevoxWear?label=release)](https://github.com/styisme/VoicevoxWear/releases)
[![license](https://img.shields.io/github/license/styisme/VoicevoxWear)](LICENSE)

最新版 **0.5.0**（`versionCode 500`）、`VOICEVOX-WEAR-0.5.0-arm64-v8a.apk`、86 MiB。

- **話すだけで、歌わない**：`s0.vvm`（歌唱モデル）を使わず、譜面や音高編集もありません。
- **クロスリンガル**：中国語は普通話の音節で片仮名に変換（単字 2.7 万＋語句 3.6 万の読み表）。日本語の漢字読みではありません。
- **完全オフライン**：辞書・音源・onnxruntime をすべて APK に内蔵し、推論は端末の CPU で行います。
- **システムの TTS エンジンにもなる**：設定 → ユーザー補助 → 音声合成で `VOICEVOX WEAR` を選べば、他のアプリや通知の読み上げにも使われます。

## できること

| 項目 | 内容 |
| --- | --- |
| 話す | 文字を入力 → ずんだもんが読み上げ。もう一度押すと停止 |
| 定型フレーズ | 最初の画面に 4 つのチップ。押すと読む、長押しで編集（最大 6 件） |
| 音声入力 | システムの音声認識を呼び出す。認識アプリが無い時計では案内だけ表示 |
| 共有・選択テキスト | `ACTION_SEND` / `ACTION_PROCESS_TEXT` で受け取ると即読み上げ |
| 音声を保存 | 「話す」を長押しで `Music/VOICEVOX/` に WAV を書き出し（MediaStore、権限不要） |
| 遅延読み上げ | 10 / 30 / 60 分後に読み上げ（フォアグラウンドサービス、画面消灯でも動く） |
| 声 | 同梱 `0.vvm` の 4 キャラ・10 話者スタイルをすべて表示 |
| クロスリンガル | 中国語 → 片仮名（オフ可）。日本語はそのまま、英数字もそのまま |
| ユーザー辞書 | 固有名詞の読みを片仮名で固定。エンジンを再起動せず反映 |
| パラメータ | 速度 0.5–2.0、音高 −0.15–0.15、抑揚 0–2.0 |
| 省電力モード | 単一スレッド＋16 kHz 出力（次回起動で有効） |
| 音源管理 | 残り 27 音源は必要時にダウンロード。ローカルの `.vvm` は SAF で取り込み |
| システム TTS | ja / zh / en を報告。速度・音高はシステム設定に追従 |
| 外観 | ダークモード（自動／ライト／ダーク）、動的カラー（Android 12+）、画面形状、チン余白 |
| 言語 | システム / 簡体中文 / English / 日本語。切り替えでアプリ全体を作り直し |
| 時計の操作 | 丸画面の左右余白、スクロール時の拡大縮小、リューズ回転でスクロール |

## 構成（一枚図）

```
 ui/   Main · Settings · Voices · Phrases · Dictionary
 tts/  VoicevoxTtsService（システム TTS エンジン）   alarm/ Scheduler · Receiver · Service
        └──────────────┬──────────────────────────────────────┘
                engine/  Engine（唯一の合成器＋8 MB LRU キャッシュ）· Installer · Prefs · UserDictStore
                audio/   Wav · Player（AudioTrack ストリーム）· Exporter（MediaStore）
                net/     VoicebankRepo（GitHub リリース）
                zh/      ZhJa（中国語→片仮名、Engine.synthesize 内の一箇所だけ）
                ↓
       voicevoxcore-android 0.17.1（JNI）＋ voicevox_onnxruntime 1.17.3
       assets/{dict 103 MB, models/0.vvm 59 MB, zh 表} → 初回起動で filesDir に展開
```

三つの規律：engine は UI を知らない（進捗コールバックのみ）、audio はエンジンを知らない（WAV バイトのみ）、
クロスリンガル変換の入口は一箇所だけ（UI・TTS・アラームが共有）。
詳しい層構造・スレッド・起動順・障害時の縮退・拡張点は **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**（中国語）。

## ドキュメント

| 文書 | 内容 |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 層と依存方向、スマホ版との対応、スレッド、起動順、データ流、縮退、保存領域、パッケージング |
| [docs/API.md](docs/API.md) | モジュール接口：シグネチャ、スレッド制約、失敗時の戻り値 |
| [docs/DECISIONS.md](docs/DECISIONS.md) | ADR（ARM64 のみ、style フィルタの不具合、起動時クラッシュの原因、Tile 見送り、AndroidX 不導入…） |
| [docs/DEVELOPMENT-CONSTRAINTS.md](docs/DEVELOPMENT-CONSTRAINTS.md) | 環境の落とし穴、検証で証明できること・できないこと、ハード制約 |
| [docs/32bit.md](docs/32bit.md) | なぜ armeabi-v7a が作れないのか |
| [CHANGELOG.md](CHANGELOG.md) | 0.1.0 → 0.5.0 |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | 同梱物と条款（原文は `docs/licenses/`） |
| [LICENSE-SCOPE.md](LICENSE-SCOPE.md) | MIT の範囲とそうでない範囲 |
| [AI_DISCLOSURE.md](AI_DISCLOSURE.md) | AI が書いた範囲と人が担った範囲 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | ビルド、変更手順、バージョン規則、やってはいけないこと |

最上位の 6 文書と `docs/API`、`docs/DEVELOPMENT-CONSTRAINTS` は 5 言語版があります（`.en` / `.ja` / `.ko` / `.zh-TW`）。アーキテクチャと意思決定記録は中国語のみです。

## サイズ

リリース版（arm64-v8a、実測）**86 MiB / 90.5 MB**：

| 内容 | サイズ |
| --- | --- |
| Open JTalk 辞書（`sys.dic` ほか） | 103 MB（圧縮後 約 24 MB） |
| 同梱音源 `0.vvm` | 59.3 MB（**非圧縮で格納**） |
| `libvoicevox_onnxruntime.so` | 15.3 MB |
| `libvoicevox_core_java_api.so` + `libc++_shared.so` | 5.4 MB |
| コード・リソース・Gson | 約 1 MB |

初回起動で辞書と `0.vvm` を `filesDir` に展開します（約 165 MB）。時計の空き容量に注意。
2 回目以降は `bundle.txt` のマーカーとファイル長の比較で再利用します。`0.vvm` を `noCompress` にしているのは、
`assets.openFd().length` を取れるようにするため——これが無いと冷起動のたびに 59 MB をコピーし直すことになります。

## 32 ビットについて

**配布は arm64-v8a のみ。** 上流の `voicevoxcore-android` には `arm64-v8a` / `x86_64` の JNI しか無く、
`voicevox_onnxruntime` も `android-arm64` / `android-x64` だけ、さらに 0.17.1 のモデル容器は VOICEVOX 独自（非公開）の
ORT ブランチを必要とします。経緯は [docs/32bit.md](docs/32bit.md)。

```bash
adb shell getprop ro.product.cpu.abilist   # 端末の ABI を確認
```

## ビルド

```bash
tools/fetch-assets.sh          # 辞書 + 0.vvm + onnxruntime + core AAR（git 管理外）
./gradlew :app:assembleRelease # JDK 17、Android SDK 34
# 出力：app/build/outputs/apk/release/app-arm64-v8a.apk
```

git に入れずスクリプトで復元するもの：`app/src/main/assets/{dict,models,licenses}`、`app/src/main/jniLibs/`、`app/libs/*.aar`。
他の ABI を出すときは `-Pwear.abis`（`jniLibs` に対応する `.so` が必要）。

### 署名

配布 APK は **debug 署名**（`CN=Android Debug`）。リリース用 keystore はリポジトリに置かず、
`NAS_*` 環境変数があれば正式署名、無ければ debug 鍵にフォールバックします。

```bash
export NAS_KEYSTORE_PATH=/path/to/release.jks NAS_KEYSTORE_PASSWORD=... \
       NAS_KEY_ALIAS=... NAS_KEY_PASSWORD=...
```

⚠️ 署名を変えるとアプリの身元が変わります：旧パッケージの端末は一旦アンインストールが必要で、
**設定・ユーザー辞書・ダウンロード済み音源・システム TTS の選択が消えます**。再インストールを受け入れられるまでは同じ debug 鍵を使います。

## 意図的にやっていないこと

- **Wear Tile**：`androidx.wear.tiles` が必要で、同梱 UI ライブラリのため `android.useAndroidX=false` を維持しています。[ADR-0007](docs/DECISIONS.md) 参照。
- **これ以上のサイズ削減**：86 MiB を許容範囲としています（[ADR-0006](docs/DECISIONS.md)）。

## ライセンス

コードは **MIT**（[LICENSE](LICENSE)）。音源・ONNX Runtime・Open JTalk 辞書は MIT ではありません。
再配布前に [LICENSE-SCOPE.md](LICENSE-SCOPE.md) と [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) を読んでください。
生成音声を公開するときは `VOICEVOX:ずんだもん` とクレジットしてください。
