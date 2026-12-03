// Keep the candidate packages outside the assessed curriculum resource namespace.
const fs = require('node:fs');
const path = require('node:path');
const {createHash} = require('node:crypto');
const {buildCatalogs} = require('./build-competency-preview.cjs');

const output = path.resolve(__dirname, '../kmp/shared/src/commonMain/composeResources/files/competency-candidates');
const sha256 = data => createHash('sha256').update(data).digest('hex');
const json = data => JSON.stringify(data) + '\n';

function build() {
  const files = new Map();
  const units = Object.entries(buildCatalogs()).map(([language, unit]) => {
    const resource = language + '.json';
    const bytes = json(unit);
    files.set(resource, bytes);
    return {language, resource, unitId: unit.unitId, candidateVersion: unit.candidateVersion,
      contentHash: unit.contentHash, sha256: sha256(bytes)};
  });
  files.set('manifest.json', json({schemaVersion: 1, units}));
  return files;
}

if (require.main === module) {
  const files = build();
  const checking = process.argv.includes('--check');
  const listed = fs.existsSync(output) ? fs.readdirSync(output) : [];
  const unknown = listed.filter(name => !files.has(name));
  if (unknown.length) throw Error('Unexpected candidate resources: ' + unknown.join(', '));
  if (checking) {
    const changed = [...files].filter(([name, contents]) => {
      const file = path.join(output, name);
      return !fs.existsSync(file) || fs.readFileSync(file, 'utf8') !== contents;
    });
    if (changed.length) throw Error('Candidate resources differ: ' + changed.map(([name]) => name).join(', '));
  } else {
    fs.mkdirSync(output, {recursive: true});
    for (const [name, contents] of files) fs.writeFileSync(path.join(output, name), contents);
  }
  console.log((files.size - 1) + ' KMP candidate units ' + (checking ? 'verified' : 'generated'));
}
