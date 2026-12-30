#!/usr/bin/env python3
"""Migrate system module list pages to unified search-section layout."""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SYSTEM_DIR = ROOT / "src" / "views" / "system"

LIST_PAGES = [
    "config/index.vue",
    "notice/index.vue",
    "post/index.vue",
    "role/index.vue",
    "menu/index.vue",
    "dept/index.vue",
    "dict/index.vue",
    "dict/data.vue",
    "role/authUser.vue",
    "user/index.vue",
]

SIMPLE_PAGES = [
    "user/authRole.vue",
    "user/authProject.vue",
    "user/profile/index.vue",
]

TOOLBAR_RE = re.compile(
    r'(\s*)<el-row :gutter="10" class="mb8">\s*(.*?)\s*<right-toolbar([^>]*)></right-toolbar>\s*</el-row>',
    re.DOTALL,
)


def normalize_search_form_block(block: str) -> str:
    block = re.sub(r'\s*v-show="showSearch"', "", block)
    block = re.sub(r'\s*label-width="[^"]*"', "", block)
    block = re.sub(r'<el-form-item\s+:label="[^"]*"\s*', "<el-form-item ", block)
    block = re.sub(r"<el-form-item\s+:label='[^']*'\s*", "<el-form-item ", block)
    block = block.replace("$t('common.action.search')", "$t('common.action.query')")
    block = re.sub(r'style="width:\s*280px"', 'style="width: 160px"', block)
    block = re.sub(r'style="width:\s*240px"', 'style="width: 160px"', block)
    block = re.sub(
        r'(<el-date-picker[^>]*?)style="width:\s*(?:280|240)px"',
        r'\1style="width: 340px"',
        block,
        flags=re.DOTALL,
    )
    block = re.sub(r'style="width:\s*100%;?"', 'style="width: 160px"', block)
    if 'class="search-form"' not in block:
        block = block.replace(
            'ref="queryForm"',
            'ref="queryForm" class="search-form"',
            1,
        )
    if ":inline=\"true\"" not in block and ":inline='true'" not in block:
        block = block.replace(
            'ref="queryForm" class="search-form"',
            'ref="queryForm" :inline="true" class="search-form"',
            1,
        )
    return block


def add_field_widths(block: str) -> str:
    def repl(match: re.Match[str]) -> str:
        tag = match.group(0)
        if "style=" in tag:
            return tag
        if tag.startswith("<el-input"):
            return tag[:-1] + ' style="width: 160px">'
        if tag.startswith("<el-select"):
            return tag[:-1] + ' style="width: 160px">'
        return tag

    return re.sub(r"<el-(?:input|select)[^>]*>", repl, block)


def flatten_dict_data_form(content: str) -> str:
    pattern = re.compile(
        r"<el-form :model=\"queryParams\" ref=\"queryForm\" size=\"small\"[^>]*>.*?</el-form>",
        re.DOTALL,
    )
    match = pattern.search(content)
    if not match:
        return content
    old = match.group(0)
    new = """<div class="search-section">
      <el-form ref="queryForm" :inline="true" :model="queryParams" size="small" class="search-form">
        <el-form-item prop="dictType">
          <el-select v-model="queryParams.dictType" style="width: 160px">
            <el-option
              v-for="item in typeOptions"
              :key="item.dictId"
              :label="item.dictName"
              :value="item.dictType"
            />
          </el-select>
        </el-form-item>
        <el-form-item prop="dictLabel">
          <el-input
            v-model="queryParams.dictLabel"
            :placeholder="$t('common.form.placeholder') + $t('system.dict.dictLabel')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item prop="status">
          <el-select v-model="queryParams.status" :placeholder="$t('system.dict.dictStatus')" clearable style="width: 160px">
            <el-option
              v-for="dict in dict.type.sys_normal_disable"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
          <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">{{ $t('common.action.reset') }}</el-button>
        </el-form-item>
      </el-form>"""
    return content.replace(old, new, 1)


def transform_toolbar(content: str, keep_columns: bool = False) -> str:
    def repl(match: re.Match[str]) -> str:
        indent = match.group(1)
        inner = match.group(2)
        toolbar_attrs = match.group(3)
        buttons = re.findall(r"<el-button[\s\S]*?</el-button>", inner)
        lines = [f"{indent}      {btn.strip()}" for btn in buttons]
        toolbar = ""
        if keep_columns:
            toolbar = (
                f'\n{indent}      <right-toolbar :search="false"{toolbar_attrs} '
                f'@queryTable="getList"></right-toolbar>'
            )
        else:
            toolbar_attrs_clean = re.sub(r"\s*:showSearch\.sync=\"showSearch\"", "", toolbar_attrs)
            if toolbar_attrs_clean.strip():
                toolbar = (
                    f'\n{indent}      <right-toolbar :search="false"{toolbar_attrs_clean} '
                    f'@queryTable="getList"></right-toolbar>'
                )
        buttons_html = "\n".join(lines)
        return (
            f"{indent}      <div class=\"search-actions\">\n"
            f"{buttons_html}{toolbar}\n"
            f"{indent}      </div>\n"
            f"{indent}    </div>"
        )

    return TOOLBAR_RE.sub(repl, content, count=1)


def wrap_search_form(content: str) -> str:
    if "class=\"search-section\"" in content:
        return content

    form_pattern = re.compile(
        r"(<el-form[^>]*ref=\"queryForm\"[^>]*>)([\s\S]*?)(</el-form>)",
        re.DOTALL,
    )
    match = form_pattern.search(content)
    if not match:
        return content

    opening, body, closing = match.groups()
    opening = normalize_search_form_block(opening)
    body = normalize_search_form_block(body)
    body = add_field_widths(body)
    new_block = (
        '    <div class="search-section">\n'
        f"      {opening.strip()}\n"
        f"{body}"
        f"      {closing.strip()}\n"
    )
    return content[: match.start()] + new_block + content[match.end() :]


def add_highlight(content: str) -> str:
    if "highlight-current-row" in content:
        return content
    if "row-key=" in content:
        return content
    return re.sub(
        r"(<el-table)(\s+v-loading=\"loading\")",
        r"\1 highlight-current-row\2",
        content,
        count=1,
    )


def remove_show_search(content: str) -> str:
    content = re.sub(r"\n\s*showSearch:\s*true,?\n", "\n", content)
    return content


def migrate_list_page(path: Path) -> None:
    content = path.read_text(encoding="utf-8")
    if 'class="app-container system-page"' not in content:
        content = content.replace('class="app-container"', 'class="app-container system-page"', 1)

    if path.as_posix().endswith("dict/data.vue"):
        content = flatten_dict_data_form(content)
    else:
        content = wrap_search_form(content)

    keep_columns = path.as_posix().endswith("user/index.vue")
    content = transform_toolbar(content, keep_columns=keep_columns)
    content = add_highlight(content)
    content = remove_show_search(content)

    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(content)
    print(f"migrated: {path.relative_to(ROOT)}")


def migrate_simple_page(path: Path) -> None:
    content = path.read_text(encoding="utf-8")
    if "profile/index.vue" in path.as_posix():
        content = content.replace(
            'class="app-container"',
            'class="app-container system-page system-profile-page"',
            1,
        )
    else:
        content = content.replace(
            'class="app-container"',
            'class="app-container system-page"',
            1,
        )
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(content)
    print(f"tagged: {path.relative_to(ROOT)}")


def main() -> int:
    for rel in LIST_PAGES:
        migrate_list_page(SYSTEM_DIR / rel)
    for rel in SIMPLE_PAGES:
        migrate_simple_page(SYSTEM_DIR / rel)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
