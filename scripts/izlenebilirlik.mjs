// Gereksinim izlenebilirlik matrisi: docs/gereksinimler.md + test kodundaki @Tag("REQ-...") → docs/izlenebilirlik.md
// Çalıştırma (repo kökünde, ek bağımlılık yok): node scripts/izlenebilirlik.mjs
import { readdirSync, readFileSync, writeFileSync } from 'node:fs'
import { basename, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const TEST_DIR = join(root, 'backend/src/test/java')
const OUTPUT = join(root, 'docs/izlenebilirlik.md')

// --- Gereksinimler: "| REQ-XXX-01 [P] | açıklama | ..." biçimindeki tablo satırları ---
function readRequirements() {
  const text = readFileSync(join(root, 'docs/gereksinimler.md'), 'utf8')
  return [...text.matchAll(/^\|\s*(REQ-[A-Z]+-\d+)\s*\[([PSD])\]\s*\|\s*([^|]+)/gm)]
    .map(([, id, scope, description]) => ({ id, scope, description: shorten(description) }))
}

function shorten(description) {
  const plain = description.split('<br>')[0].replace(/\*\*|\\/g, '').trim()
  return plain.length <= 120 ? plain : plain.slice(0, 120).replace(/\s+\S*$/, '') + '…'
}

// --- Testler: her test metodu, kendi etiketleri + sınıfının etiketleriyle ---
function readTests(file) {
  const className = basename(file, '.java')
  const kind = className.endsWith('IT') ? 'integration' : className.endsWith('E2ETest') ? 'e2e' : 'unit'
  const tests = []
  let classTags = []
  let tags = []
  let isTest = false
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    if (/^\s*(\/\/|\/?\*)/.test(line)) continue // yorum satırı
    for (const [, tag] of line.matchAll(/@Tag\("(REQ-[^"]+)"\)/g)) tags.push(tag)
    if (/^\s*@(Test|ParameterizedTest|RepeatedTest)\b/.test(line)) isTest = true
    if (/^\s*((public|abstract|final|static) )*class \w+/.test(line)) {
      classTags = [...classTags, ...tags]
      tags = []
    } else if (isTest && /^\s*(public )?void \w+\(/.test(line)) {
      tests.push({ className, kind, tags: new Set([...classTags, ...tags]) })
      tags = []
      isTest = false
    }
  }
  return tests
}

const requirements = readRequirements()
const tests = readdirSync(TEST_DIR, { recursive: true })
  .filter((path) => /(Test|IT)\.java$/.test(path))
  .sort()
  .flatMap((path) => readTests(join(TEST_DIR, path)))

const rows = requirements.map((req) => {
  const matching = tests.filter((test) => test.tags.has(req.id))
  return { ...req, count: matching.length, classes: [...new Set(matching.map((t) => t.className))].sort() }
})
const inScope = rows.filter((row) => row.scope !== 'D')
const untested = inScope.filter((row) => row.count === 0)
const known = new Set(requirements.map((req) => req.id))
const unknownTags = [...new Set(tests.flatMap((test) => [...test.tags]))].filter((tag) => !known.has(tag)).sort()
const countOf = (kind) => tests.filter((test) => test.kind === kind).length

const lines = [
  '# Gereksinim İzlenebilirlik Matrisi',
  '',
  '> Bu dosya üretilir, elle düzenlenmez: `node scripts/izlenebilirlik.mjs`',
  '> Kaynak: `docs/gereksinimler.md` ve test kodundaki `@Tag("REQ-...")` etiketleri.',
  '',
  '## Özet',
  '',
  '| Ölçüt | Sayı |',
  '|---|---|',
  `| Toplam REQ (kapsam içi) | ${inScope.length} |`,
  `| Testli REQ | ${inScope.length - untested.length} |`,
  `| Testsiz REQ | ${untested.length} |`,
  `| Unit test | ${countOf('unit')} |`,
  `| Integration test | ${countOf('integration')} |`,
  ...(countOf('e2e') ? [`| E2E test | ${countOf('e2e')} |`] : []),
  `| REQ etiketi taşımayan test | ${tests.filter((test) => test.tags.size === 0).length} |`,
  '',
  'Sayılar **test metodu** sayısıdır. Parametreli bir test burada 1 sayılır; Maven çıktısında her parametre ayrı test',
  'göründüğü için oradaki toplam daha yüksektir. Birden çok REQ doğrulayan test, her birinin satırında sayılır.',
  '',
  '## Testi olmayan gereksinimler',
  '',
  ...(untested.length ? untested.map((row) => `- **${row.id}**: ${row.description}`) : ['Yok.']),
  '',
  ...(unknownTags.length
    ? ['## Gereksinim listesinde bulunmayan etiketler', '', ...unknownTags.map((tag) => `- ${tag}`), '']
    : []),
  '## Matris',
  '',
  '| REQ | Açıklama | Test sayısı | Test sınıfları |',
  '|---|---|---|---|',
  ...rows.map((row) => `| ${row.id}${row.scope === 'D' ? ' [D]' : ''} | ${row.description} | ${row.count} | ${row.classes.join(', ') || '—'} |`),
  '',
]
writeFileSync(OUTPUT, lines.join('\n'))
console.log(`docs/izlenebilirlik.md yazıldı: ${inScope.length} REQ, ${untested.length} testsiz, ${tests.length} test metodu`)
