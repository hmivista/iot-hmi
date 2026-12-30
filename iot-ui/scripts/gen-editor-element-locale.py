#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
生成 Element UI 的简中 / 繁中语言包

背景：
  编辑器用的 Element UI 2.13.2 是以 UMD 单文件（lib/element-ui/index.js）引入的，
  它内置的中文语言包没有注册到 ELEMENT.lang，只有 lib/element-ui/locale/en.js 挂了 ELEMENT.lang.en。
  结果就是「英文 → 中文」切回来时，ELEMENT.locale() 找不到 zh-CN 包，组件内置文案（下拉空态、
  日期面板、上传、分页、MessageBox、Popconfirm 等）会停在上一次的语言上。
  繁体更没有现成包，Element 2.13.2 官方就不带 zh-TW。

做法：
  从 index.js 里把内置的 zh-CN 对象原样抽出来，注册成 ELEMENT.lang['zh-CN']；
  再用 OpenCC（s2t）只转字形得到 zh-TW。两份文件都放在 lib/element-ui/locale/，
  由 entry/editor-deps.js 与 entry/show-all.js 在 Element 之后加载。

维护：
  升级 Element 版本后重跑本脚本即可；平时不用手改生成出来的两个文件。
  用法：
      python3 iot-ui/scripts/gen-editor-element-locale.py
      python3 iot-ui/scripts/gen-editor-element-locale.py --check
"""
import json
import os
import subprocess
import sys

from opencc import OpenCC

HERE = os.path.dirname(os.path.abspath(__file__))
EDITOR = os.path.normpath(os.path.join(HERE, '..', 'public', 'editor'))
BUNDLE = os.path.join(EDITOR, 'lib', 'element-ui', 'index.js')
OUT_DIR = os.path.join(EDITOR, 'lib', 'element-ui', 'locale')

CN_BANNER = """/**
 * Element UI 2.13.2 简体中文语言包（本地副本）
 *
 * 打包进 index.js 的默认语言包不会注册到 ELEMENT.lang，切到英文再切回中文就找不回来。
 * 这里把同一份对象单独成文件注册为 ELEMENT.lang['zh-CN']，让 core/i18n.js 的三语切换
 * （zh / zh-TW / en）每次都能拿到确定的语言包。
 * 由 iot-ui/scripts/gen-editor-element-locale.py 从 index.js 抽取生成，勿手改；
 * 导出形态与 element-ui 官方 locale 文件一致（module.exports = exports.default）。
 */"""

TW_BANNER = """/**
 * Element UI 2.13.2 繁体中文语言包
 *
 * 由同目录 zh-CN.js 经 OpenCC（s2t，标准繁体字形）转换生成，只转字形不改措辞，
 * key 结构与 zh-CN 完全一致。Element 2.13.2 官方没有内置 zh-TW，这里补一份，
 * 避免繁体界面里混进简体文案（下拉空态、日期面板、上传、分页等组件内置文案）。
 * 由 iot-ui/scripts/gen-editor-element-locale.py 生成，勿手改。
 */"""

UMD = """(function (global, factory) {
  if (typeof define === 'function' && define.amd) {
    define('element/locale/__NAME__', ['module', 'exports'], factory);
  } else if (typeof exports !== 'undefined') {
    factory(module, exports);
  } else {
    var mod = {
      exports: {}
    };
    factory(mod, mod.exports);
    global.ELEMENT.lang = global.ELEMENT.lang || {};
    global.ELEMENT.lang['__NAME__'] = mod.exports;
  }
})(this, function (module, exports) {
  'use strict';

  exports.__esModule = true;
  exports.default = __BODY__;
  module.exports = exports['default'];
});
"""

# 官方 zh-CN 包里有、但 index.js 内联对象里缺的段：el-empty 的空状态描述。
# 少了它 el-empty 在中文下没有文案可显示，补成官方原话。
MISSING_SECTIONS = {
    'empty': {'description': '暂无数据'},
}


def extract_zh_cn():
    """用 node 解析 index.js 里内联的 zh-CN 对象，输出 JSON 字符串。"""
    script = """
const fs = require('fs');
const code = fs.readFileSync(process.argv[1], 'utf8');
const anchor = code.indexOf('无匹配数据');
if (anchor < 0) { console.error('index.js 里没找到中文语言包锚点'); process.exit(2); }
const start = code.lastIndexOf('{el:{', anchor);
if (start < 0) { console.error('没找到 {el:{ 起点'); process.exit(2); }
let depth = 0, end = -1;
for (let i = start; i < code.length; i++) {
  const ch = code[i];
  if (ch === '{') depth++;
  else if (ch === '}') { depth--; if (depth === 0) { end = i + 1; break; } }
}
if (end < 0) { console.error('对象括号不配对'); process.exit(2); }
const obj = eval('(' + code.slice(start, end) + ')');
process.stdout.write(JSON.stringify(obj));
"""
    out = subprocess.run(['node', '-e', script, BUNDLE], capture_output=True, text=True)
    if out.returncode != 0:
        sys.exit(out.stderr.strip() or '抽取 Element 中文语言包失败')
    return json.loads(out.stdout)


def convert(node, cc):
    if isinstance(node, str):
        return cc.convert(node)
    if isinstance(node, list):
        return [convert(v, cc) for v in node]
    if isinstance(node, dict):
        return {k: convert(v, cc) for k, v in node.items()}
    return node


def render(name, banner, data):
    body = json.dumps(data, ensure_ascii=False, indent=2)
    # UMD 模板里有大量花括号，不能用 str.format；只替换两个占位标记
    code = UMD.replace('__NAME__', name).replace('__BODY__', body)
    return banner + '\n' + code + '\n'


def main():
    check = '--check' in sys.argv[1:]
    cn = extract_zh_cn()
    el = cn.setdefault('el', {})
    for section, value in MISSING_SECTIONS.items():
        el.setdefault(section, dict(value))
    tw = convert(cn, OpenCC('s2t'))

    targets = {
        'zh-CN': render('zh-CN', CN_BANNER, cn),
        'zh-TW': render('zh-TW', TW_BANNER, tw),
    }

    stale = []
    for name, text in targets.items():
        path = os.path.join(OUT_DIR, name + '.js')
        old = open(path, encoding='utf-8').read() if os.path.exists(path) else ''
        if old == text:
            continue
        if check:
            stale.append(name)
        else:
            with open(path, 'w', encoding='utf-8') as fh:
                fh.write(text)

    if check:
        if stale:
            sys.exit('与 Element 内置语言包不同步：' + '、'.join(stale) + '（重跑本脚本）')
        print('Element 语言包与 index.js 同步')
    else:
        print('已生成 lib/element-ui/locale/zh-CN.js、zh-TW.js')


if __name__ == '__main__':
    main()
