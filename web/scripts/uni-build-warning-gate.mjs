import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const warningPattern = /(?:DEPRECATION\s+WARNING|\bWARNING\b|不兼容标签选择器)/i;

function assertClean(output) {
    if (warningPattern.test(output)) {
        process.stderr.write('UNI_BUILD_WARNING_GATE_FAILED: compiler warning detected\n');
        process.exitCode = 1;
        return false;
    }
    return true;
}

if (process.argv.includes('--check-output')) {
    assertClean(readFileSync(0, 'utf8'));
} else {
    const webRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
    const builds = [
        ['--workspace', 'user-h5', 'run', 'build:h5'],
        ['--workspace', 'user-h5', 'run', 'build:mp-weixin'],
        ['--workspace', 'role-workbench-h5', 'run', 'build:h5'],
        ['--workspace', 'warehouse-h5', 'run', 'build:h5']
    ];
    for (const args of builds) {
        const command = process.platform === 'win32'
            ? {
                executable: process.env.ComSpec || 'cmd.exe',
                args: ['/d', '/s', '/c', `npm.cmd ${args.join(' ')}`]
            }
            : { executable: 'npm', args };
        const result = spawnSync(command.executable, command.args, { cwd: webRoot, encoding: 'utf8' });
        const output = `${result.stdout || ''}${result.stderr || ''}`;
        process.stdout.write(result.stdout || '');
        process.stderr.write(result.stderr || '');
        if (result.error) {
            process.stderr.write(`UNI_BUILD_WARNING_GATE_FAILED: ${result.error.message}\n`);
        }
        if (result.status !== 0 || !assertClean(output)) {
            process.exitCode = result.status || 1;
            break;
        }
    }
}
