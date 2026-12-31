#!/usr/bin/env bash
#
# OnlyOffice Personal WASM 资源 —— 版本升级脚本
# ============================================================================
# 用途：将 onlyoffice/ 目录下的 OnlyOffice 资源升级到新版本。
#
# 背景：
#   - onlyoffice/ 资源已纳入本项目 git 管理（约 1.2GB，不频繁更新）。
#   - 克隆本项目后无需运行本脚本，资源已随仓库就绪。
#   - 仅当需要升级到 OnlyOffice 新版本时才运行此脚本。
#
# 工作流程：
#   1. 从源仓库拉取指定版本的资源到临时目录
#   2. 用新版本覆盖 onlyoffice/（旧版本由 git 历史保留，无需手动备份）
#   3. 打印差异摘要，提示用 git review + commit 提交升级
#
# 用法：
#   bash scripts/update-onlyoffice.sh              # 升级到默认版本（脚本内 VERSION）
#   bash scripts/update-onlyoffice.sh 9.3.0.140    # 升级到指定版本
#
set -euo pipefail

# ---------- 配置（按需修改） ----------
# 项目根目录（脚本位于 <root>/scripts/ 下）
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
ONLYOFFICE_DIR="$PROJECT_DIR/onlyoffice"
TEMP_DIR="$PROJECT_DIR/.onlyoffice-tmp"

# 目标版本（OnlyofficePersonal 仓库的 tag/branch）
VERSION="${1:-9.3.0.133}"

# 源仓库（如更换镜像请改这里）
REPO="${ONLYOFFICE_REPO:-https://github.com/qiufengxiaozhu/OnlyofficePersonal.git}"
# ======================================

echo "== OnlyOffice 资源升级 =="
echo "目标版本 : $VERSION"
echo "源仓库   : $REPO"
echo "目标目录 : $ONLYOFFICE_DIR"
echo

# 1. 准备临时目录
echo "[1/4] 准备临时目录..."
rm -rf "$TEMP_DIR"
mkdir -p "$TEMP_DIR"

# 2. 克隆指定版本（浅克隆，只要这一个 tag）
echo "[2/4] 克隆 OnlyofficePersonal@$VERSION ..."
git clone --depth 1 --single-branch --branch "$VERSION" "$REPO" "$TEMP_DIR/repo"

# 3. 用新版本覆盖 onlyoffice/
echo "[3/4] 覆盖资源文件..."
# 版本目录（形如 9.3.0.x-<hash>）
rm -rf "$ONLYOFFICE_DIR"/9.3.*
shopt -s nullglob
new_dirs=( "$TEMP_DIR/repo"/9.3.*/ )
if [ "${#new_dirs[@]}" -gt 0 ]; then
  mv "${new_dirs[@]}" "$ONLYOFFICE_DIR/"
  echo "  - 已更新版本目录: ${new_dirs[*]##*/}"
fi
shopt -u nullglob

# 顶层文件与固定子目录
for item in office.html onlyoffice.html precompress.sh LICENSE.txt README_EN.md assets blank docs; do
  if [ -e "$TEMP_DIR/repo/$item" ]; then
    rm -rf "$ONLYOFFICE_DIR/$item"
    mv "$TEMP_DIR/repo/$item" "$ONLYOFFICE_DIR/"
    echo "  - 已更新: $item"
  fi
done

# 4. 清理临时目录
echo "[4/4] 清理临时目录..."
rm -rf "$TEMP_DIR"

echo
echo "== 升级完成 =="
echo "目录大小: $(du -sh "$ONLYOFFICE_DIR" | cut -f1)"
echo
echo "下一步："
echo "  1. 本地启动应用，验证文档比对/预览功能正常"
echo "  2. 检查改动:   git -C \"$PROJECT_DIR\" status"
echo "  3. 提交升级:   git -C \"$PROJECT_DIR\" add onlyoffice && git -C \"$PROJECT_DIR\" commit -m \"chore: 升级 OnlyOffice 资源到 $VERSION\""
echo "  (旧版本由 git 历史保留，如需回滚执行 git revert 即可)"
