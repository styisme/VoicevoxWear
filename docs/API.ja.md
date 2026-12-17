# 内部 API

**日本語** · [简体中文](API.md) · [繁體中文](API.zh-TW.md) · [English](API.en.md) · [한국어](API.ko.md)

ここに書くのは**モジュール間のインターフェース**です。誰が誰を呼べるか、どのスレッドで動かすか、失敗したとき何を返すか。
外部プロトコルではありません——本アプリは HTTP を提供しません（スマホ版にはあり、ウォッチ版にはありません。[DECISIONS.md](DECISIONS.md) の ADR-0006）。

読む順序の推奨：`Engine` → `audio` → `tts` → その他。

---

## engine/Engine.kt

プロセス内で唯一の合成器。全呼び出し元が同じモデルと同じロックを共有します。

| メンバー | シグネチャ | スレッド | 説明 |
| --- | --- | --- | --- |
| `ensure` | `(Context, onProgress: (String, Int) -> Unit = {_,_->}) -> Unit` | **バックグラウンド必須** | 準備完了までブロック。既に準備済みなら即戻る。`onProgress` は呼び出しスレッド（メインではない）で発火するので呼び出し側が `ui.post` |
| `synthesize` | `(text: String, styleId: Int, speed: Float, pitch: Float, intonation: Float) -> ByteArray` | **バックグラウンド必須** | WAV バイトを返す。未準備なら `IllegalStateException("エンジン未準備")` |
| `synthesize` | `(text, styleId, prefs: Prefs) -> ByteArray` | 同上 | `prefs` の 3 パラメータを使う最頻出のオーバーロード |
| `styles` / `visibleStyles` | `() -> List<Style>` | 任意 | 現在は等価：読み込み済みの全トーキングスタイル（キャラ名、次に styleId 順） |
| `isReady` | `() -> Boolean` | 任意 | `synthesizer != null` |
| `loadModel` | `(File) -> Boolean` | バックグラウンド | ホットロード。失敗時は false を返し半端な状態を残さない |
| `removeModel` | `(File) -> Boolean` | バックグラウンド | 先にアンロードしてから削除。内蔵音源は UI 側で止めるのでここでは判定しない |
| `applyUserDict` | `(Context) -> Boolean` | バックグラウンド | 辞書変更後に `useUserDict` を付け替える。エンジン再起動は**不要** |
| `lastWav` | `() -> ByteArray?` | 任意 | 直近の合成結果（書き出し用） |
| `isLowPower` | `() -> Boolean` | 任意 | 初期化時に読んだ省電力モードのスナップショット |
| `modelsDir` | `() -> File?` | 任意 | 音源ディレクトリ。未初期化なら null |
| `builtinModelNames` | `() -> Set<String>` | 任意 | 現在は常に `{"0.vvm"}` |

`Style` データクラス：`styleId`、`character`、`name`、`model: File`、`builtin: Boolean`、`label = "キャラ・style"`。

**不変条件**

- キャッシュキーは出力に影響する全パラメータを覆うこと：`styleId|speed|pitch|intonation|sampleRate|spoken`。パラメータ追加時は同じ変更でキーも直す。
- `sampleRate` と `lowPower` は `ensure()` で一度だけ読む。省電力モードの変更はアプリ再起動が必要。
- `refreshStyles()` が除外するのは `SING` / `SINGING_TEACHER` / `FRAME_DECODE` のみ。**`STREAMING_TALK` は通常のトーキングスタイルで除外してはいけない**（0.17.1 の `0.vvm` の 10 件はすべてこの型で、除外すると空になる）。

## engine/Installer.kt

| メンバー | 説明 |
| --- | --- |
| `ensureInstalled(context, onProgress): Paths` | `assets/dict` と `assets/models/*.vvm` を `filesDir/voicevox/` へ展開。`bundle.txt` が一致し辞書ディレクトリがあれば省略 |
| `builtinModelNames(): Set<String>` | 内蔵音源名。UI はこれで削除を禁止する |
| `BUNDLE_VERSION = "0.17.1-w1"` | 内蔵アセットを変えたら必ず更新 |

コピーは `.part` + rename。中断しても半端なファイルが完成品として使われません。

## engine/Prefs.kt

`SharedPreferences("voicevox_wear")`。全フィールドに既定値と範囲クランプがあります。

| フィールド | 型 | 既定 | 範囲 |
| --- | --- | --- | --- |
| `styleId` | Int | `DEFAULT_STYLE`（3、ずんだもん ノーマル） | 任意。使用前に `ensureStyleAvailable`／TTS が検証 |
| `speed` | Float | 1.0 | 0.5 – 2.0 |
| `pitch` | Float | 0.0 | −0.15 – 0.15 |
| `intonation` | Float | 1.0 | 0 – 2.0 |
| `zhToJa` | Boolean | true | クロスリンガル |
| `lowPower` | Boolean | false | 単一スレッド + 16 kHz、次回起動から |
| `lastText` | String | 空 | 直近に読むテキスト |
| `phrases()` / `savePhrases()` | List<String> | `["我到了","稍等一下","好的"]` | 最大 6 件、JSON 保存 |
| `history()` / `pushHistory()` | List<String> | 空 | 12 件、先頭が最新 |

JSON 解析失敗はすべて既定値にフォールバックし、例外は投げません。

## engine/UserDictStore.kt

`filesDir/user_dict.json`、形式は `[{"surface","pronunciation","accent"}]`。

| メンバー | 説明 |
| --- | --- |
| `list(context): List<Word>` | 読み失敗時は空リスト |
| `add(context, surface, pronunciation): Boolean` | **先に `UserDictWord(...)` を試作して読みを検証**。不正なら false。同じ surface は上書き |
| `remove(context, surface)` | 1 件削除 |
| `toCore(context): UserDict?` | 空なら null（呼び出し側は付けない）。組み立て失敗も null |

読みはカタカナ必須。UI の 2 段階入力（語 → 読み）はこの制約のためです。

## zh/ZhJa.kt

中国語 → カタカナの音素化。純関数 + 遅延読み込みの表 1 つ。

| メンバー | 説明 |
| --- | --- |
| `attach(context)` | `WearApp.onCreate` から呼ぶ。以降 `engine()` が設定と assets を読める |
| `engine(text): String` | **唯一の公開入口**。スイッチ OFF、漢字なし、仮名を含む、表の読み失敗 → そのまま返す |
| `shouldConvert(text)` | `hasHan && !hasKana` |
| `stripTones` / `pinyinToKana` / `hasHan` / `hasKana` / `isHan` | テストとデバッグ用 |

表：`assets/zh/chars.tsv`（2.7 万字、`字\t拼音`）、`assets/zh/phrases.tsv`（3.6 万語、`語\t拼音 拼音`）。
語句優先、4 字 → 2 字 → 1 字へ後退。どれも無ければ元の字を OpenJTalk に渡します。

**既知の限界**：短母音、`-n/-ng` はともに `ン`、`e` は `オ` 列、声調は完全に無視。音節近似であり、目標は「日本語音源で中国語が聞き取れる」ことで、標準的な日本語の借用音ではありません。

## audio/Wav.kt

VOICEVOX が出力する RIFF/PCM16 のみ解析します。

```kotlin
data class Info(sampleRate: Int, channels: Int, dataOffset: Int, dataLength: Int) {
    val durationMs: Long
}
fun parse(bytes: ByteArray): Info?   // WAV でない／fmt か data が無い → null
```

44 バイト固定ではなくチャンクを走査するので、`fmt ` の拡張（`cbSize`、`fact`）も扱えます。

## audio/Player.kt

| メンバー | 説明 |
| --- | --- |
| `play(wav, onState: (Boolean) -> Unit = {})` | `stop()` 後に `AudioTrack`（ストリーム）を作り直し、**メインスレッドで即 `onState(true)`**。再生スレッド終了／中断時に `onState(false)` |
| `stop()` | 停止フラグ、pause/flush、スレッド中断 |
| `isPlaying()` | 現在音が出ているか |

終了前にバッファの尻（`tailMs = バッファ長 + 120 ms`）を待ちます。待たないと最後の音節が切れます。`onState` は再生スレッドから来るので UI 側で `ui.post`。

## audio/Exporter.kt

`save(context, wav, baseName): String`、利用者向けパスを返します。

- Android 10 以降：`MediaStore.Audio` に `Music/VOICEVOX/<name>.wav` として挿入、`IS_PENDING=1 → 書き込み → 0`。**ストレージ権限は不要**。
- Android 9 以下：`getExternalFilesDir(Music)` に書く（本プロジェクトの minSdk 26 なので実際は 26–28 が該当）。

失敗は例外。呼び出し側が捕まえて「保存に失敗：理由」を出します。

## net/VoicebankRepo.kt

| メンバー | 説明 |
| --- | --- |
| `list(): List<Asset>` | `VOICEVOX/voicevox_vvm` の `0.17.1` リリース資産を読む。**`s*.vvm`（歌声）は除外** |
| `download(asset, dest, onProgress: (Int) -> Unit)` | `.part` に書いてから rename。進捗はバイト単位 |
| `Asset(name, size, url)` / `sizeText` | 一覧表示用 |

署名検証はしません。読み込み時に core が meta を解析し、壊れたパッケージは `loadVoiceModel` の段階で失敗してエンジンは落ちません。

## tts/VoicevoxTtsService.kt

システム TTS エンジン（`TextToSpeechService`）。対外契約：

| コールバック | 挙動 |
| --- | --- |
| `onGetVoices` | 言語ごとにプレースホルダ voice 1 つ（既定音色の逆引き用）+ style × 3 言語ごとに `voicevox-<styleId>-<suffix>` |
| `onGetDefaultVoiceNameFor` | その言語のプレースホルダ名 |
| `onIsValidVoiceName` / `onLoadVoice` | `voicevox-*` 形式かつ styleId が現行一覧にあるもののみ |
| `onIsLanguageAvailable` / `onLoadLanguage` | ja / zh / en。国コードは `TtsCompat.availability` が判定 |
| `onSynthesizeText` | **Binder スレッドでは即戻る**。合成は単一 `worker` スレッドへ |
| `onStop` | `stopRequested=true; generation++`。合成中のチャンクは次のチェックポイントで抜ける |

音色の優先順位：システムで選択中の voice > `Prefs.styleId` > 一覧の先頭。
速度／音高：システム値をアプリの基準に乗算／加算（`rate/100` と `log2(pitch/100)`）し、両方効きます。
出力は `callback.start(sampleRate, ENCODING_PCM_16BIT, channels)` → `audioAvailable(...)` のチャンクで流し、チャンクごとに `rangeStart` で字幕進捗を報告します。

**スレッド制約**：Binder スレッドで重い処理をしないこと。呼び出し側が先にタイムアウトして「無音」と判断します。

## tts/TtsCompat.kt

純関数群：`placeholderVoiceName` / `defaultVoiceName` / `styleIdOf` / `availability`。voice 名の文字列プロトコルをここに集約し、UI とサービスで二重実装しないため。

## tts/TtsCheckDataActivity.kt

旧式の `CHECK_TTS_DATA` 探査に応答（Huawei EMUI / HarmonyOS は優先エンジン設定前に問い合わせる）。UI なし（`Theme.NoDisplay`）。

## alarm/

| メンバー | 説明 |
| --- | --- |
| `AlarmScheduler.schedule(context, minutes, text)` | `RTC_WAKEUP`。正確アラーム権限があれば `setExactAndAllowWhileIdle`、無ければ `setAndAllowWhileIdle` |
| `AlarmScheduler.cancel(context)` | 同じ `requestCode`（1001）を取消 |
| `AlarmReceiver` | `startForegroundService` のみ。合成はしない |
| `SpeakAlarmService` | フォアグラウンドサービス（`mediaPlayback`）：`startForeground` → バックグラウンドで `ensure` + `synthesize` + `Player.play`。再生終了・例外・60 秒ウォッチドッグで `stopSelf()` |

`alarm_speaking` チャネルは `IMPORTANCE_LOW`（鳴らさず、プロセスを生かすだけ）。

## ui/

| クラス | 役割 |
| --- | --- |
| `Locales` | 言語定数 + `wrap(Context)`。Application と Activity の両方が呼ぶ |
| `BaseActivity` | `attachBaseContext` で言語を差し替え、`onCreate` でウィンドウ背景を補う |
| `MainActivity` | 状態機械（`warming`/`synthesizing`/`lastError`）、フレーズチップ、音声入力、書き出し、`ACTION_SEND`/`ACTION_PROCESS_TEXT`、`showFallback` |
| `SettingsActivity` | 音色、3 パラメータ、クロスリンガル、フレーズ、辞書、遅延読み上げ、省電力、外観（テーマ/取色/形状/チン）、言語、音源入口、このアプリについて |
| `VoicesActivity` | 導入済み一覧（内蔵は削除不可）、リモート取得、SAF 取り込み |
| `PhrasesActivity` | フレーズの追加削除（上限 6） |
| `DictionaryActivity` | 2 段階入力で追加、長押し削除。変更後に `Engine.applyUserDict` |

uikit で使う部品：`UikitButton`、`UikitListItem`、`UikitSlider`、`UikitProgressBar`、`UikitPickerActivity`、`UikitFullInputActivity`、`UikitFullListActivity`、`UikitFullConfirmActivity`、`UikitFullTextActivity`、`UikitTheme`、`UikitUi`、`UikitConfig`、`WearHardwareUtils`。

> `UikitProgressBar` は**コードでしか作れません**（引数 1 つのコンストラクタのみ）。XML に置くと `setContentView` で `InflateException`。
