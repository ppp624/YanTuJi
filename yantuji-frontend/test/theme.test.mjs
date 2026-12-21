import test from 'node:test';
import assert from 'node:assert/strict';
import { applyTheme, currentTheme, initTheme, DEFAULT_THEME_COLOR } from '../src/theme.js';

const store = new Map();
const props = {};
let dark = false;

globalThis.localStorage = {
  getItem: (k) => (store.has(k) ? store.get(k) : null),
  setItem: (k, v) => store.set(k, String(v))
};
globalThis.document = {
  documentElement: {
    classList: {
      toggle: (_name, on) => { dark = Boolean(on); },
      contains: (name) => name === 'dark' && dark
    },
    style: {
      setProperty: (k, v) => { props[k] = v; }
    }
  }
};

function reset() {
  store.clear();
  for (const k of Object.keys(props)) delete props[k];
  dark = false;
}

test('applyTheme uses server profile and normalizes color to uppercase', () => {
  reset();
  const result = applyTheme({ themeMode: 'dark', themeColor: '#abcdef' });
  assert.deepEqual(result, { mode: 'dark', color: '#ABCDEF' });
  assert.equal(dark, true);
  assert.equal(props['--brand'], '#ABCDEF');
  assert.equal(props['--el-color-primary'], '#ABCDEF');
  assert.equal(store.get('yantuji_theme_mode'), 'dark');
});

test('invalid color falls back to the default and light is the default mode', () => {
  reset();
  const result = applyTheme({ themeMode: 'solarized', themeColor: 'not-a-color' });
  assert.equal(result.mode, 'light');
  assert.equal(result.color, DEFAULT_THEME_COLOR);
  assert.equal(dark, false);
});

test('initTheme reads cached first-paint values and currentTheme reflects them', () => {
  reset();
  store.set('yantuji_theme_mode', 'dark');
  store.set('yantuji_theme_color', '#123456');
  const applied = initTheme();
  assert.equal(applied.color, '#123456');
  assert.deepEqual(currentTheme(), { mode: 'dark', color: '#123456' });
});

test('applyTheme derives Element Plus shades from the brand color', () => {
  reset();
  applyTheme({ themeMode: 'light', themeColor: '#000000' });
  assert.equal(props['--brand-deep'], '#000000');
  assert.equal(props['--el-color-primary-dark-2'], '#000000');
  assert.equal(props['--el-color-primary-light-9'].startsWith('#'), true);
});
