import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const script = path.join(path.dirname(fileURLToPath(import.meta.url)), 'uni-build-warning-gate.mjs');

test('warning gate rejects compiler warning output', () => {
    const result = spawnSync(process.execPath, [script, '--check-output'], {
        input: 'DEPRECATION WARNING [legacy-js-api]: deprecated',
        encoding: 'utf8'
    });
    assert.notEqual(result.status, 0);
});

test('warning gate accepts clean compiler output', () => {
    const result = spawnSync(process.execPath, [script, '--check-output'], {
        input: 'DONE Build complete.',
        encoding: 'utf8'
    });
    assert.equal(result.status, 0, result.stderr);
});

test('warning gate can execute the real workspace builds', () => {
    const result = spawnSync(process.execPath, [script], {
        encoding: 'utf8',
        maxBuffer: 10 * 1024 * 1024
    });
    assert.equal(
        result.status,
        0,
        `warning gate failed: ${result.error?.message || result.stderr || result.stdout}`
    );
    assert.doesNotMatch(
        `${result.stdout || ''}${result.stderr || ''}`,
        /warning/i,
        'warning gate emitted a warning while executing workspace builds'
    );
});
