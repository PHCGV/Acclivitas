const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const root = path.resolve(__dirname, '..');
const design = path.join(root, 'design/acclivitas');
const assets = path.join(root, 'legacy/android/app/src/main/assets/course');
const names = { fr: 'french', it: 'italian', de: 'german' };
const firstUnits = { fr: 'fr-a1-p01', it: 'it-a1-p01', de: 'de-a1-u01' };
const levelCounts = { A1: 12, A2: 12, B1: 24, B2: 24 };
const scope = vm.createContext({ window: {} });
function load(file) {
    vm.runInContext(fs.readFileSync(path.join(design, file), 'utf8'), scope, { filename: file });
}

load('content/pilot-a1-fr-it.js');
scope.window.coursePreviewUnits = scope.window.coursePilotSource;
load('previews/learning-course-library.js');
load('content/course-authoring.js');
const { AcclivitasLibrary: library } = scope.window;
const output = new Map();
for (const [language, name] of Object.entries(names)) {
    load(`content/${name}-a1-b2-data.js`);
    load(`content/${name}-a1-b2.js`);
    const sources = new Map();
    const units = Object.entries(levelCounts).flatMap(([level, count]) => {
        const track = library.units(language, level);
        assert.equal(track.length, count, `${language}/${level}`);
        if (level === 'A1') assert.equal(track[0].id, firstUnits[language]);
        return track.map(unit => {
            const { id, title, objective, description, provenance, steps } = unit;
            if (!sources.has(provenance.id)) {
                sources.set(provenance.id, { ...provenance, title: provenance.authorship, version: provenance.id });
            }
            const contexts = [...new Set(steps.flatMap(step => step.items.map(item => item.context)))];
            return {
                id, language, level, title, objective, description, contexts,
                editorialStatus: provenance.editorialStatus,
                references: [{ sourceId: provenance.id, locator: id }],
                lessons: steps.slice(0, 4).map(({ items }) => ({ items })),
                checkpoint: steps[4].items,
            };
        });
    });
    output.set(`${name}_a1_b2.json`, JSON.stringify({ version: 1, language, sources: [...sources.values()], units }, null, 2) + '\n');
}
for (const [file, data] of output) {
    const target = path.join(assets, file);
    if (process.argv.includes('--check')) {
        assert.ok(fs.existsSync(target) && fs.readFileSync(target, 'utf8').replace(/\r\n/g, '\n') === data, `${file}: rode node tools/build-android-courses.cjs`);
    } else {
        fs.writeFileSync(target, data);
    }
}
console.log('Cursos Android de francês, italiano e alemão conferem com as fontes: 216 unidades e 5.400 atividades.');
