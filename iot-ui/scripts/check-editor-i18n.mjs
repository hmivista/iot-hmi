#!/usr/bin/env node
/**
 * 编辑器 i18n 校验
 *
 * 用法：node iot-ui/scripts/check-editor-i18n.mjs [--verbose]
 *
 * 检查项（错误会让退出码变 1）：
 *   1. zh.js 与 en.js 的 key 集合、顺序是否完全一致
 *   2. 两个文件的文案是否为空
 *   3. 占位符（{name}）是否一致：zh 有 {keys}，en 也必须有
 *   4. 代码里 $t('x') 引用的 key 是否都在词典里
 *   5. 英文词条里是否混入中文
 *   6. zh-TW.js（由生成器产出）的 key、顺序、占位符是否与 zh.js 完全对齐
 *
 * 提示项（不影响退出码，但应该逐步清零）：
 *   7. 模板 / 脚本里还没替换的硬编码中文
 *   8. 词典里没有任何地方引用的 key
 */
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const EDITOR = path.resolve(HERE, '../public/editor');
const I18N_DIR = path.join(EDITOR, 'assets/scripts/i18n');
const SCAN_JS_DIR = path.join(EDITOR, 'assets/scripts');
const TEMPLATE = path.join(EDITOR, 'index.html');
const VERBOSE = process.argv.includes('--verbose');

const CJK = /[\u4e00-\u9fa5]/;
const errors = [];
const notices = [];

/** 在沙箱里执行词条文件，取回 { key: text } 的有序字典 */
function loadDict(file) {
  const code = fs.readFileSync(file, 'utf8');
  const sandbox = { window: {}, console };
  vm.createContext(sandbox);
  vm.runInContext(code, sandbox, { filename: file });
  const messages = sandbox.window.I18N_MESSAGES || {};
  const locale = Object.keys(messages)[0];
  const dict = messages[locale] || {};
  return { locale, keys: Object.keys(dict), dict };
}

function placeholders(text) {
  const found = [];
  String(text).replace(/\{(\w+)\}/g, (_, name) => {
    found.push(name);
    return '';
  });
  return found.sort();
}

/** 递归收集待扫描文件 */
function walk(dir, out = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name === 'lib' || entry.name === 'i18n') continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, out);
    else if (entry.name.endsWith('.js')) out.push(full);
  }
  return out;
}

/** 去掉 // 与 块注释，保留字符串内容（字符串里的中文才算残留文案） */
function stripComments(code) {
  let out = '';
  let i = 0;
  const n = code.length;
  let state = 'code';
  let quote = '';
  while (i < n) {
    const ch = code[i];
    const next = code[i + 1];
    if (state === 'code') {
      if (ch === '/' && next === '/') { state = 'line'; i += 2; continue; }
      if (ch === '/' && next === '*') { state = 'block'; i += 2; continue; }
      if (ch === '"' || ch === "'" || ch === '`') { state = 'string'; quote = ch; out += ch; i++; continue; }
      out += ch;
      i++;
      continue;
    }
    if (state === 'line') {
      if (ch === '\n') { state = 'code'; out += ch; }
      i++;
      continue;
    }
    if (state === 'block') {
      if (ch === '*' && next === '/') { state = 'code'; i += 2; continue; }
      if (ch === '\n') out += ch;
      i++;
      continue;
    }
    // string：处理转义，遇到同种引号结束
    if (ch === '\\') { out += ch + (next || ''); i += 2; continue; }
    if (ch === quote) { state = 'code'; out += ch; i++; continue; }
    out += ch;
    i++;
  }
  return out;
}

/** 从模板里剔除注释、style、script，只留会被渲染的标记 */
function htmlMarkup(html) {
  return html
    .replace(/<!--[\s\S]*?-->/g, (m) => m.replace(/[^\n]/g, ' '))
    .replace(/<style[\s\S]*?<\/style>/gi, (m) => m.replace(/[^\n]/g, ' '))
    .replace(/<script[\s\S]*?<\/script>/gi, (m) => m.replace(/[^\n]/g, ' '));
}

function lineOf(text, index) {
  let line = 1;
  for (let i = 0; i < index && i < text.length; i++) if (text[i] === '\n') line++;
  return line;
}

// ---- 1~3、5：词典本身 ----
const zh = loadDict(path.join(I18N_DIR, 'zh.js'));
const en = loadDict(path.join(I18N_DIR, 'en.js'));

if (zh.keys.length !== en.keys.length) {
  errors.push(`词条数量不一致：zh ${zh.keys.length} 条 / en ${en.keys.length} 条`);
}
const maxLen = Math.max(zh.keys.length, en.keys.length);
for (let i = 0; i < maxLen; i++) {
  const zk = zh.keys[i];
  const ek = en.keys[i];
  if (zk !== ek) {
    errors.push(`第 ${i + 1} 条 key 不一致：zh='${zk}' ↔ en='${ek}'（key 必须同序同名）`);
    continue;
  }
  const zv = zh.dict[zk];
  const ev = en.dict[ek];
  if (typeof zv !== 'string' || !zv.trim()) errors.push(`zh 文案为空：${zk}`);
  if (typeof ev !== 'string' || !ev.trim()) errors.push(`en 文案为空：${ek}`);
  if (CJK.test(ev)) errors.push(`en 文案混入中文：${ek} → ${ev}`);
  const zp = placeholders(zv).join(',');
  const ep = placeholders(ev).join(',');
  if (zp !== ep) errors.push(`占位符不一致：${zk}（zh {${zp}} / en {${ep}}）`);
}

// ---- 6：繁体词条（生成物）必须与 zh.js 严丝合缝 ----
// zh-TW.js 由 iot-ui/scripts/gen-editor-i18n-zhtw.py 从 zh.js 生成，
// 这里只校验结构：key 同序同名、非空、占位符一致。字形对不对靠生成器保证。
const twFile = path.join(I18N_DIR, 'zh-TW.js');
if (!fs.existsSync(twFile)) {
  errors.push('缺少繁体词条 i18n/zh-TW.js（跑 iot-ui/scripts/gen-editor-i18n-zhtw.py 生成）');
} else {
  const tw = loadDict(twFile);
  if (tw.locale !== 'zh-TW') errors.push(`zh-TW.js 注册的词典名应为 'zh-TW'，实际是 '${tw.locale}'`);
  if (tw.keys.length !== zh.keys.length) {
    errors.push(`繁体词条数量不一致：zh ${zh.keys.length} 条 / zh-TW ${tw.keys.length} 条`);
  }
  const twMax = Math.max(tw.keys.length, zh.keys.length);
  for (let i = 0; i < twMax; i++) {
    const tk = tw.keys[i];
    const zk = zh.keys[i];
    if (zk !== tk) {
      errors.push(`第 ${i + 1} 条 key 不一致：zh='${zk}' ↔ zh-TW='${tk}'（繁体必须由 zh.js 生成，不要手改）`);
      continue;
    }
    const tv = tw.dict[tk];
    if (typeof tv !== 'string' || !tv.trim()) errors.push(`zh-TW 文案为空：${tk}`);
    if (placeholders(zh.dict[zk]).join(',') !== placeholders(tv).join(',')) {
      errors.push(`繁体占位符不一致：${tk}（zh 与 zh-TW 的 {name} 必须相同）`);
    }
  }
}

// ---- 4：代码里引用的 key ----
const known = new Set(zh.keys);
const referenced = new Set();
const refPattern = /(?:\$t|I18N\.t)\(\s*['"]([^'"]+)['"]/g;

function collectRefs(text) {
  let m;
  while ((m = refPattern.exec(text))) {
    referenced.add(m[1]);
    if (!known.has(m[1])) errors.push(`引用了不存在的 key：${m[1]}`);
  }
}

const templateRaw = fs.readFileSync(TEMPLATE, 'utf8');
collectRefs(templateRaw);

const jsFiles = walk(SCAN_JS_DIR);
for (const file of jsFiles) collectRefs(fs.readFileSync(file, 'utf8'));
collectRefs(fs.readFileSync(path.join(EDITOR, 'assets/scripts/core/i18n.js'), 'utf8'));

// ---- 6：残留中文 ----
const leftovers = [];

const markup = htmlMarkup(templateRaw);
let mm;
const attrCjk = /\b(?:title|placeholder|label|content|aria-label|empty-text)="([^"]*)"|>([^<>]*)</g;
while ((mm = attrCjk.exec(markup))) {
  const value = mm[1] != null ? mm[1] : mm[2];
  if (value && CJK.test(value)) {
    leftovers.push({ file: 'index.html', line: lineOf(markup, mm.index), text: value.trim().slice(0, 80) });
  }
}

/**
 * 标了 i18n-ignore 的行不做残留检查。
 * 用于字体族名、CSS 字面值这类「中英通用、翻译反而看不懂」的内容：
 *   // i18n-ignore                              单行
 *   行内 start 标记 … 行内 end 标记              区块
 * 注意标记必须写在注释里，别混进字符串，否则会跟着字符串一起输出。
 */
function ignoredLines(raw) {
  const set = new Set();
  let inBlock = false;
  raw.split('\n').forEach((line, i) => {
    if (/i18n-ignore-start/.test(line)) { inBlock = true; set.add(i + 1); return; }
    if (/i18n-ignore-end/.test(line)) { inBlock = false; set.add(i + 1); return; }
    if (inBlock || /i18n-ignore/.test(line)) set.add(i + 1);
  });
  return set;
}

for (const file of jsFiles) {
  if (file.endsWith(`i18n${path.sep}zh.js`)) continue;
  const raw = fs.readFileSync(file, 'utf8');
  const skip = ignoredLines(raw);
  const code = stripComments(raw);
  const strCjk = /(['"`])((?:\\.|(?!\1)[^\\])*)\1/g;
  let sm;
  while ((sm = strCjk.exec(code))) {
    const value = sm[2];
    if (CJK.test(value) && !skip.has(lineOf(code, sm.index))) {
      leftovers.push({
        file: path.relative(EDITOR, file),
        line: lineOf(code, sm.index),
        text: value.trim().slice(0, 80)
      });
    }
  }
}

// ---- 7：未使用词条 ----
const unused = zh.keys.filter((key) => !referenced.has(key));

// ---- 输出 ----
console.log(`词典：zh ${zh.keys.length} 条 / en ${en.keys.length} 条`);

if (errors.length) {
  console.error(`\n✗ 错误 ${errors.length} 条：`);
  errors.forEach((line) => console.error('  - ' + line));
} else {
  console.log('✓ key 一致、占位符一致、引用全部存在');
}

if (unused.length) {
  notices.push(`未被引用的词条 ${unused.length} 条` + (VERBOSE ? '：\n  ' + unused.join('\n  ') : ''));
}

if (leftovers.length) {
  const byFile = new Map();
  for (const item of leftovers) byFile.set(item.file, (byFile.get(item.file) || 0) + 1);
  const summary = [...byFile.entries()].map(([f, c]) => `${f}(${c})`).join('、');
  notices.push(`待替换的硬编码中文 ${leftovers.length} 处：${summary}`);
  if (VERBOSE) leftovers.forEach((it) => notices.push(`  ${it.file}:${it.line}  ${it.text}`));
}

if (notices.length) {
  console.log('\n· 提示：');
  notices.forEach((line) => console.log('  - ' + line));
}

if (leftovers.length || unused.length) {
  console.log('\n（加 --verbose 看明细）');
}

process.exit(errors.length ? 1 : 0);
