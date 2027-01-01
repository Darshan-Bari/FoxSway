// Run from the repository root with Node and the authenticated GitHub CLI.
import { execFileSync } from 'node:child_process';
import { copyFileSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const repo = 'Darshan-Bari/FoxSway';
const api = path => JSON.parse(execFileSync('gh', ['api', 'repos/' + repo + path], { encoding: 'utf8' }));
const release = api('/releases/latest');
const values = { version: release.tag_name, stars: api('').stargazers_count };
if (!/^v?[0-9][\w.-]*$/.test(values.version)) throw Error('Unexpected release tag');

let count = 0;
const releases = JSON.parse(execFileSync('gh', [
  'api', '--paginate', '--slurp', 'repos/' + repo + '/releases?per_page=100'
], { encoding: 'utf8' }));
for (const item of releases.flat()) {
  if (item.draft) continue;
  for (const file of item.assets) {
    if (file.state === 'uploaded' && /\.apk$/i.test(file.name)) count += file.download_count;
  }
}
values.downloads = count.toLocaleString('en-US');

for (const abi of ['arm64-v8a', 'armeabi-v7a', 'x86_64']) {
  const file = release.assets.find(a => a.name === 'FoxSway-' + abi + '.apk' && a.state === 'uploaded');
  if (!file) throw Error('Missing release APK for ' + abi);
  values[abi] = (file.size / 1e6).toFixed(2) + ' MB';
}
if (!release.assets.some(a => a.name === 'SHA256SUMS.txt')) throw Error('Missing checksums');

// Stage only the public site and the original app artwork. No Android build artifacts.
const out = 'build/pages/';
mkdirSync(out + 'assets', { recursive: true });
mkdirSync(out + 'fonts', { recursive: true });
for (const file of ['style.css', 'app.js', 'obtainium.svg', 'fonts/manrope.woff2', 'fonts/OFL.txt']) {
  copyFileSync('website/' + file, out + file);
}
for (const name of ['home', 'youtube', 'accounts', 'music-playing', 'music']) {
  copyFileSync('images/foxsway-' + name + '.png', out + 'assets/' + name + '.png');
}
copyFileSync('branding/foxsway/foxsway.svg', out + 'assets/foxsway.svg');
copyFileSync('branding/foxsway/social-preview.png', out + 'assets/social-preview.png');
copyFileSync('app/src/main/res/drawable-nodpi/foxsway_dusk.jpg', out + 'assets/dusk.jpg');

const html = readFileSync('website/index.html', 'utf8').replace(/{{([^}]+)}}/g, (_, key) => {
  if (!Object.hasOwn(values, key)) throw Error('Unknown template value ' + key);
  return values[key];
});
writeFileSync(out + 'index.html', html);
console.log('FoxSway Pages', values);
