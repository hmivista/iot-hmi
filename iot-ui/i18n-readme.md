# Internationalization (i18n) Implementation Documentation

## 1. Architecture
The project uses `vue-i18n@8` for internationalization.

### Core Files
- `src/lang/index.js`: Main configuration file. It detects browser language or uses the `language` cookie.
- `src/lang/zh.js`: Chinese language resource.
- `src/lang/en.js`: English language resource.
- `src/components/LangSelect/index.vue`: Language switcher component.

## 2. Usage
### In Templates
Use `$t('key')` to translate text.
Example: `<el-tooltip :content="$t('navbar.theme')">`

### In Script
Use `this.$t('key')` to translate text.
Example: `this.$message({ message: this.$t('lock.success') })`

### In Functional Components
Use `context.parent.$t('key')`.

## 3. Maintenance
To add a new language:
1. Create a new file in `src/lang/` (e.g., `es.js`).
2. Register the new language in `src/lang/index.js`.
3. Add the language option to `src/components/LangSelect/index.vue`.

## 4. Testing Plan
1. **Initial Load**: Verify the app detects the browser language correctly.
2. **Switching**: Click the language icon in the Navbar and switch between Chinese and English.
3. **Persistence**: Refresh the page after switching and ensure the selected language is remembered.
4. **Coverage**: Check the Sidebar, Breadcrumb, TagsView, and Lock screen for correct translations.
5. **Localization**: Ensure ElementUI components (date pickers, etc.) use the correct locale.
