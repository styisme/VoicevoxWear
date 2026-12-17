#!/usr/bin/env bash
# 拉取运行期需要的二进制资产。仓库里不放这些文件（.gitignore 挡着），
# 本地开发与 CI 都先跑一遍这个脚本。
#
#   tools/fetch-assets.sh                 # 词典 + 内置音源 + arm64 的 onnxruntime
#   WEAR_ABIS="arm64-v8a armeabi-v7a" tools/fetch-assets.sh
#
# 版本可覆盖：VVM_VERSION=0.17.1 ORT_VERSION=1.17.3 tools/fetch-assets.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MAIN="$ROOT/app/src/main"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

VVM_VERSION="${VVM_VERSION:-0.17.1}"
ORT_VERSION="${ORT_VERSION:-1.17.3}"
# 只有 0.vvm：ずんだもん（ノーマル/あまあま/ツンツン/セクシー）在里面，
# 四国めたん / 春日部つむぎ / 雨晴はう 与它共用同一套模型权重（models/ras.bin），
# 删条目省不出体积，所以界面上 10 个说话 style 全部列出（见 docs/DECISIONS.md ADR-0002）。
VVM_FILES="${VVM_FILES:-0.vvm}"
WEAR_ABIS="${WEAR_ABIS:-arm64-v8a}"

echo "==> Open JTalk 词典"
curl -sSL -o "$TMP/dic.tar.gz" \
  https://github.com/r9y9/open_jtalk/releases/download/v1.11.1/open_jtalk_dic_utf_8-1.11.tar.gz
rm -rf "$MAIN/assets/dict"
mkdir -p "$MAIN/assets/dict"
tar xzf "$TMP/dic.tar.gz" -C "$MAIN/assets/dict" --strip-components=1

echo "==> 内置音源 $VVM_FILES (v$VVM_VERSION)"
mkdir -p "$MAIN/assets/models" "$MAIN/assets/licenses"
for f in $VVM_FILES; do
  curl -sSL -o "$MAIN/assets/models/$f" \
    "https://github.com/VOICEVOX/voicevox_vvm/releases/download/$VVM_VERSION/$f"
done
curl -sSL -o "$MAIN/assets/licenses/voicevox_vvm_TERMS.txt" \
  "https://github.com/VOICEVOX/voicevox_vvm/releases/download/$VVM_VERSION/TERMS.txt"

echo "==> voicevox_onnxruntime $ORT_VERSION"
for abi in $WEAR_ABIS; do
  case "$abi" in
    arm64-v8a) src=arm64 ;;
    x86_64)    src=x64 ;;
    armeabi-v7a)
      # 官方没有这个产物（vv-bin 支持在 VOICEVOX 自建的 ORT 里，源码不公开），
      # 详见 docs/32bit.md。真拿到手了就放进 jniLibs/armeabi-v7a，脚本不代劳。
      echo "    跳过 armeabi-v7a：需要自备 libvoicevox_onnxruntime.so（见 docs/32bit.md）"
      continue
      ;;
    *) echo "    未知 ABI $abi"; continue ;;
  esac
  mkdir -p "$MAIN/jniLibs/$abi"
  curl -sSL -o "$TMP/ort-$src.tgz" \
    "https://github.com/VOICEVOX/onnxruntime-builder/releases/download/voicevox_onnxruntime-$ORT_VERSION/voicevox_onnxruntime-android-$src-$ORT_VERSION.tgz"
  tar xzf "$TMP/ort-$src.tgz" -C "$TMP"
  cp "$TMP/voicevox_onnxruntime-android-$src-$ORT_VERSION/lib/libvoicevox_onnxruntime.so" \
     "$MAIN/jniLibs/$abi/"
done
if [ -d "$TMP/voicevox_onnxruntime-android-arm64-$ORT_VERSION" ]; then
  cp "$TMP/voicevox_onnxruntime-android-arm64-$ORT_VERSION/TERMS.txt" \
     "$MAIN/assets/licenses/voicevox_onnxruntime_TERMS.txt"
fi

echo "==> VOICEVOX CORE 的 AAR"
mkdir -p "$ROOT/app/libs"
if [ ! -f "$ROOT/app/libs/voicevoxcore-android-0.17.1.aar" ]; then
  curl -sSL -o "$ROOT/app/libs/voicevoxcore-android-0.17.1.aar" \
    "https://raw.githubusercontent.com/styisme/VoicevoxAndroid/main/app/libs/voicevoxcore-android-0.17.1.aar"
fi

echo "==> 完成"
du -sh "$MAIN/assets" "$MAIN/jniLibs" 2>/dev/null || true
