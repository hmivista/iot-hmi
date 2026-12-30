#!/usr/bin/env python3
"""
编辑器繁体中文词条生成器

用法：
  python3 iot-ui/scripts/gen-editor-i18n-zhtw.py [--check]

做的事：
  读 iot-ui/public/editor/assets/scripts/i18n/zh.js，
  用 OpenCC（s2t，标准繁体字形）转成繁体，写到同目录 zh-TW.js。

约定：
  * 只转字形，不改措辞：key、顺序、占位符 {name} 全部原样保留，所以
    zh / zh-TW / en 三份词典的 key 顺序天然一致，check-editor-i18n.mjs 能直接比对。
  * 文件头（第一段块注释）是手写的，生成时整段保留，不参与转换。
  * 简体中文里混着的英文（macOS、Ctrl+C）与 key 名都是 ASCII，转换不影响。

依赖：
  pip install opencc-python-reimplemented
"""
import sys
import pathlib

try:
    from opencc import OpenCC
except ImportError:  # pragma: no cover
    sys.exit('需要 opencc：pip install opencc-python-reimplemented')

HERE = pathlib.Path(__file__).resolve().parent
I18N_DIR = HERE.parent / 'public' / 'editor' / 'assets' / 'scripts' / 'i18n'
ZH = I18N_DIR / 'zh.js'
ZH_TW = I18N_DIR / 'zh-TW.js'

# 生成文件的文件头（手写，重新生成时原样复用；用繁体字，与转换后的正文一致）
HEADER = """/**
 * 編輯器詞條（繁體中文）
 *
 * 來源與維護規則：
 *   1. 本文件由 zh.js 經 OpenCC（s2t，標準繁體字形）轉換生成，**只轉字形、不改措辭**，
 *      key、順序、佔位符與 zh.js 完全一致。不要手工改本文件——下次重新生成會被覆蓋。
 *   2. 新增或修改詞條時改 zh.js 與 en.js，然後重新生成：
 *        python3 iot-ui/scripts/gen-editor-i18n-zhtw.py
 *   3. 三份詞典（zh / zh-TW / en）的 key 必須一一對應、順序一致；
 *      跑 `node iot-ui/scripts/check-editor-i18n.mjs` 校驗。
 */
"""


def split_header(text: str):
    """把文件拆成 (块注释头, 其余部分)；没有块注释时头为空。"""
    stripped = text.lstrip()
    if not stripped.startswith('/*'):
        return '', text
    end = text.index('*/') + 2
    # 去掉头后面的一个换行，避免与 HEADER 自带的换行重复
    rest = text[end:]
    if rest.startswith('\r\n'):
        rest = rest[2:]
    elif rest.startswith('\n'):
        rest = rest[1:]
    return text[:end], rest


def main() -> int:
    check_only = '--check' in sys.argv
    source = ZH.read_text(encoding='utf-8')
    _, body = split_header(source)
    body = body.replace("window.I18N_MESSAGES['zh']", "window.I18N_MESSAGES['zh-TW']")
    converted = OpenCC('s2t').convert(body)
    output = HEADER + converted

    if check_only:
        current = ZH_TW.read_text(encoding='utf-8')
        if current != output:
            print('zh-TW.js 与 zh.js 不同步，请重新运行本脚本')
            return 1
        print('zh-TW.js 与 zh.js 同步')
        return 0

    ZH_TW.write_text(output, encoding='utf-8')
    print(f'已生成 {ZH_TW.relative_to(HERE.parent)}')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
