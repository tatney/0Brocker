import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { execFileSync, spawnSync } from 'node:child_process';

const root = fileURLToPath(new URL('../', import.meta.url));
const channel = process.argv[2] || 'preview';
const notes = process.argv.slice(3).join(' ').trim();
if (!['preview', 'live-qa', 'live'].includes(channel) || !notes) {
  console.error('Usage: node scripts/build-apk.mjs preview|live-qa|live "Change notes"');
  process.exit(1);
}
const at = value => path.join(root, value);
const git = (...args) => execFileSync('git', args, { cwd: root, encoding: 'utf8' }).trim();
fs.mkdirSync(at('.scratch'), { recursive: true });
const lock = at('.scratch/android-build.lock');
let lockFd;
try { lockFd = fs.openSync(lock, 'wx'); }
catch { throw new Error('Another tracked APK build is active. If it crashed, inspect and remove .scratch/android-build.lock.'); }
try {
  const versionPath = at('android-version.properties');
  const current = fs.readFileSync(versionPath, 'utf8').match(/^versionCode=(\d+)\r?$/m);
  if (!current) throw new Error('Missing Android version counter');
  const historyPath = at('docs/android-builds.json');
  const history = fs.existsSync(historyPath) ? JSON.parse(fs.readFileSync(historyPath, 'utf8')) : [];
  const code = Math.max(Number(current[1]), 5, ...history.map(entry => entry.versionCode)) + 1;
  const date = new Intl.DateTimeFormat('en-CA', { timeZone: 'Africa/Nairobi', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date());
  const versionName = '1.0.0-' + channel + '.' + date.replaceAll('-', '') + '.' + code;
  const archiveRelative = 'apk/archive/' + date + '-build-' + code + '-' + channel;
  const archive = at(archiveRelative);
  if (fs.existsSync(archive)) throw new Error('Archive already exists: ' + archiveRelative);
  // Failed builds consume their number; never reuse it.
  fs.writeFileSync(versionPath, 'versionCode=' + code + '\nversionName=' + versionName + '\n');
  const commit = git('rev-parse', 'HEAD');
  const dirty = git('status', '--porcelain').length > 0;
  const patch = execFileSync('git', ['diff', '--binary', 'HEAD'], { cwd: root });
  const untracked = git('ls-files', '--others', '--exclude-standard').split('\n').filter(Boolean);
  const extraSources = untracked.map(name => ({ name, contents: fs.readFileSync(at(name)) }));
  const variantFlag = channel === 'preview' ? ' -PpreviewApp=true' : channel === 'live-qa' ? ' -PliveQaApp=true' : '';
  const result = spawnSync('cmd.exe', ['/d', '/s', '/c', 'gradlew.bat :androidApp:assembleDebug' + variantFlag + ' --offline --console=plain'], { cwd: root, stdio: 'inherit' });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error('APK build failed; build ' + code + ' remains reserved.');
  const source = at('androidApp/build/outputs/apk/debug/androidApp-debug.apk');
  const filename = 'Hive-' + channel + '-' + date + '-build-' + code + '.apk';
  fs.mkdirSync(archive, { recursive: true });
  const destination = path.join(archive, filename);
  fs.copyFileSync(source, destination, fs.constants.COPYFILE_EXCL);
  fs.writeFileSync(path.join(archive, 'source.patch'), patch, { flag: 'wx' });
  for (const { name, contents } of extraSources) {
    const target = path.join(archive, 'untracked-source', name);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, contents, { flag: 'wx' });
  }
  const entry = {
    versionCode: code, versionName, date, timeZone: 'Africa/Nairobi', builtAtUtc: new Date().toISOString(),
    channel, buildType: 'debug', applicationId: channel === 'preview' ? 'com.homeapp.preview' : channel === 'live-qa' ? 'com.homeapp.liveqa' : 'com.homeapp',
    commit, dirty, notes, apk: archiveRelative + '/' + filename,
    sha256: crypto.createHash('sha256').update(fs.readFileSync(destination)).digest('hex'),
    sourcePatch: archiveRelative + '/source.patch', untrackedSourceFiles: untracked,
  };
  fs.writeFileSync(path.join(archive, 'build.json'), JSON.stringify(entry, null, 2) + '\n', { flag: 'wx' });
  history.push(entry);
  fs.writeFileSync(historyPath, JSON.stringify(history, null, 2) + '\n');
  console.log('Archived ' + entry.apk + '\nVersion: ' + versionName + '\nSHA-256: ' + entry.sha256);
} finally {
  fs.closeSync(lockFd);
  fs.unlinkSync(lock);
}
