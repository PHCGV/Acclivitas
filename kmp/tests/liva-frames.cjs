const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const root = path.resolve(__dirname, '../..');
const resources = path.join(root, 'kmp/shared/src/commonMain/composeResources');

test('all Liva frames preserve the approved catalog, duration, source and 320px canvas', () => {
  const catalog = JSON.parse(fs.readFileSync(path.join(root, 'design/acclivitas/motion/catalog.json')));
  const manifest = JSON.parse(fs.readFileSync(path.join(resources, 'files/liva/manifest.json')));
  assert.equal(manifest.fps, 20);
  assert.equal(manifest.version, catalog.version);
  assert.equal(manifest.clips.length, 34);
  assert.equal(manifest.clips.reduce((n, c) => n + c.frames, 0), 1044);
  for (const clip of manifest.clips) {
    assert.equal(clip.frames, catalog.poses[clip.id].frames);
    assert.equal(clip.durationMs, clip.frames * 50);
    assert.equal(clip.loop, clip.id === 'idle');
    const source = path.join(root, 'design/acclivitas/previews/tres-direcoes/assets', clip.variant === '2d' ? '2d' : '', `${clip.id}.webp`);
    assert.equal(clip.sourceSha256, crypto.createHash('sha256').update(fs.readFileSync(source)).digest('hex'));
    assert.ok(fs.existsSync(path.join(resources, `drawable/liva_${clip.variant}_${clip.id}.webp`)));
    const folder = path.join(resources, `files/liva/${clip.variant}/${clip.id}`);
    assert.equal(fs.readdirSync(folder).length, clip.frames);
    for (let index = 0; index < clip.frames; index++) {
      const png = fs.readFileSync(path.join(folder, `${String(index).padStart(3, '0')}.png`));
      assert.equal(png.subarray(1, 4).toString(), 'PNG');
      assert.equal(png.readUInt32BE(16), 320);
      assert.equal(png.readUInt32BE(20), 320);
    }
  }
});
