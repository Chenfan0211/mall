import { readFileSync } from 'node:fs';
import { globSync } from 'node:fs';
import { test } from 'node:test';
import assert from 'node:assert/strict';

test('user H5 must not send client-controlled userId in API payloads', () => {
    const files = [
        ...globSync('user-h5/src/pages/**/*.{vue,ts}', { cwd: 'web' }),
        ...globSync('user-h5/src/stores/**/*.ts', { cwd: 'web' })
    ];
    const violations = files.flatMap((file) => {
        const lines = readFileSync(`web/${file}`, 'utf8').split(/\r?\n/);
        return lines
            .map((line, index) => ({ file, line: index + 1, text: line.trim() }))
            .filter(({ text }) => /\b(?:legacyUserId|userId)\s*:/.test(text));
    });

    assert.deepEqual(violations, [], `client subject fields found:\n${violations
        .map(({ file, line, text }) => `${file}:${line} ${text}`)
        .join('\n')}`);
});
