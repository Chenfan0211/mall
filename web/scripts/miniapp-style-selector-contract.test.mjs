import assert from 'node:assert/strict';
import { readdir, readFile } from 'node:fs/promises';
import path from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const scriptsDir = path.dirname(fileURLToPath(import.meta.url));
const sourceRoot = path.resolve(scriptsDir, '../user-h5/src');
const safeClassByTag = {
  b: 'uni-inline-bold',
  em: 'uni-inline-emphasis',
  h2: 'uni-heading-2',
  h3: 'uni-heading-3',
  h4: 'uni-heading-4',
  i: 'uni-inline-icon',
  p: 'uni-paragraph',
  small: 'uni-small-text',
  span: 'uni-inline-text',
  strong: 'uni-strong-text'
};
const unsupportedTagSelector = new RegExp(
  `(^|[,\\s>+~(])(${Object.keys(safeClassByTag).join('|')})(?=[\\s,>{:.#\\[)])`,
  'gm'
);

async function collectVueFiles(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const nested = await Promise.all(entries.map((entry) => {
    const target = path.join(directory, entry.name);
    if (entry.isDirectory()) {
      return collectVueFiles(target);
    }
    return entry.isFile() && entry.name.endsWith('.vue') ? [target] : [];
  }));
  return nested.flat();
}

async function collectStyleFiles(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const nested = await Promise.all(entries.map((entry) => {
    const target = path.join(directory, entry.name);
    if (entry.isDirectory()) {
      return collectStyleFiles(target);
    }
    return entry.isFile() && /\.(?:css|sass|scss)$/.test(entry.name) ? [target] : [];
  }));
  return nested.flat();
}

function relative(file) {
  return path.relative(sourceRoot, file).replaceAll('\\', '/');
}

test('微信小程序模板中的语义标签必须带跨端安全类名', async () => {
  const violations = [];
  for (const file of await collectVueFiles(sourceRoot)) {
    const source = await readFile(file, 'utf8');
    for (const tag of Object.keys(safeClassByTag)) {
      const openingTag = new RegExp(`<${tag}(?=\\s|>)(?:[^>"']|"[^"]*"|'[^']*')*>`, 'g');
      for (const match of source.matchAll(openingTag)) {
        const className = safeClassByTag[tag];
        const hasSafeClass = new RegExp(`\\bclass=["'][^"']*\\b${className}\\b[^"']*["']`).test(match[0]);
        if (!hasSafeClass) {
          violations.push(`${relative(file)}: ${match[0]}`);
        }
      }
    }
  }

  assert.deepEqual(violations, [], `缺少跨端安全类名：\n${violations.join('\n')}`);
});

test('微信小程序样式不得使用 HTML 语义标签选择器', async () => {
  const violations = [];
  for (const file of await collectVueFiles(sourceRoot)) {
    const source = await readFile(file, 'utf8');
    const styleBlocks = [...source.matchAll(/<style\b[^>]*>([\s\S]*?)<\/style>/g)];
    for (const block of styleBlocks) {
      const style = block[1].replace(/\/\*[\s\S]*?\*\//g, '');
      unsupportedTagSelector.lastIndex = 0;
      for (const match of style.matchAll(unsupportedTagSelector)) {
        const line = source.slice(0, block.index + match.index).split(/\r?\n/).length;
        violations.push(`${relative(file)}:${line}: ${match[2]}`);
      }
    }
  }

  for (const file of await collectStyleFiles(sourceRoot)) {
    const source = (await readFile(file, 'utf8')).replace(/\/\*[\s\S]*?\*\//g, '');
    unsupportedTagSelector.lastIndex = 0;
    for (const match of source.matchAll(unsupportedTagSelector)) {
      const line = source.slice(0, match.index).split(/\r?\n/).length;
      violations.push(`${relative(file)}:${line}: ${match[2]}`);
    }
  }

  assert.deepEqual(violations, [], `残留 b/i 标签选择器：\n${violations.join('\n')}`);
});
