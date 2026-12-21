#!/usr/bin/env node
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const name = process.argv[2];
if (!name || !/^[a-z][a-z0-9]*$/.test(name)) {
  console.error('usage: node scripts/check-module.mjs <module-name>');
  process.exit(2);
}

const root = process.cwd();
const errors = [];
const read = (p) => readFileSync(join(root, p), 'utf8');
const moduleBase = `yantuji-backend/src/main/java/com/yantuji/module/${name}`;

for (const layer of ['controller', 'dto', 'entity', 'mapper', 'service']) {
  const dir = join(root, moduleBase, layer);
  if (!existsSync(dir) || !readdirSync(dir).some((f) => f.endsWith('.java'))) {
    errors.push(`missing backend layer: ${moduleBase}/${layer}`);
  }
}

const apiPath = 'yantuji-frontend/src/api/index.js';
if (!existsSync(join(root, apiPath)) || !read(apiPath).includes(`${name}Api`)) {
  errors.push(`missing ${name}Api in ${apiPath}`);
}

const VIEW_ALIASES = {
  exam: 'ExamBook', error: 'ErrorBook', todo: 'Todos', stage: 'Stages',
  stats: 'Analytics', user: 'Settings', diary: 'Diary', pomodoro: 'Pomodoro'
};
const ROUTE_ALIASES = {
  exam: 'exams', error: 'errors', todo: 'todos', stage: 'stages',
  stats: 'analytics', user: 'settings', diary: 'diary', pomodoro: 'pomodoro'
};
const viewName = VIEW_ALIASES[name] || name[0].toUpperCase() + name.slice(1);
const viewPath = `yantuji-frontend/src/views/${viewName}.vue`;
if (!existsSync(join(root, viewPath))) errors.push(`missing view: ${viewPath}`);

const router = read('yantuji-frontend/src/router/index.js');
const route = ROUTE_ALIASES[name] || name;
if (!router.includes(`path: '${route}'`)) {
  errors.push(`missing route for ${name} (expected '${route}')`);
}

const testBase = `yantuji-backend/src/test/java/com/yantuji/module/${name}`;
if (!existsSync(join(root, testBase)) ||
    !readdirSync(join(root, testBase), { recursive: true }).some((f) => String(f).endsWith('Test.java'))) {
  errors.push(`missing offline tests under ${testBase}`);
}

const verify = read('scripts/verify.mjs');
if (!verify.includes(name)) {
  errors.push(`scripts/verify.mjs has no guard mentioning ${name}`);
}

if (errors.length) {
  console.error(`FAIL ${name}: ${errors.length} gap(s)`);
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}

console.log(`PASS ${name}: five layers, API, view, route, tests and verify guard present`);
