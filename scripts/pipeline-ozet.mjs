// Pipeline özet tabloları: test ve kapsam raporlarını okuyup GitHub'ın çalışma özetine Markdown tablo yazar.
// Çalıştırma (repo kökünde, ek bağımlılık yok): node scripts/pipeline-ozet.mjs unit|integration|e2e
// Yerelde GITHUB_STEP_SUMMARY tanımlı olmadığı için tablo ekrana yazılır.
import { appendFileSync, existsSync, readdirSync, readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const target = join(root, 'backend/target')

// --- Test sonuçları: Surefire ve Failsafe'in sınıf başına yazdığı TEST-*.xml dosyaları ---
function readTests(folder, include) {
  const dir = join(target, folder)
  const files = existsSync(dir) ? readdirSync(dir).filter(f => /^TEST-.*\.xml$/.test(f) && include(f)) : []
  const total = { tests: 0, failed: 0, skipped: 0, seconds: 0 }
  for (const file of files) {
    const suite = readFileSync(join(dir, file), 'utf8').match(/<testsuite\s[^>]*>/)[0]
    const value = name => Number((suite.match(new RegExp(`\\s${name}="([^"]*)"`))?.[1] ?? '0').replaceAll(',', ''))
    total.tests += value('tests')
    total.failed += value('failures') + value('errors')
    total.skipped += value('skipped')
    total.seconds += value('time')
  }
  return files.length > 0 ? total : null
}

function duration(seconds) {
  const whole = Math.round(seconds)
  return whole < 60 ? `${whole} sn` : `${Math.floor(whole / 60)} dk ${whole % 60} sn`
}

// --- Kapsam: jacoco.xml'de her düzeyin toplam sayaçları, alt öğelerinden sonra (en sonda) gelir ---
function ratio(xml, type) {
  const counters = [...xml.matchAll(new RegExp(`<counter type="${type}" missed="(\\d+)" covered="(\\d+)"/>`, 'g'))]
  if (counters.length === 0) return null
  const [, missed, covered] = counters.at(-1).map(Number)
  return covered / (missed + covered)
}

// Aşağı yuvarlanır: sınırın hemen altındaki değer sınıra eşitmiş gibi görünmesin
function percent(value) {
  if (value === null) return '—'
  return '%' + (Math.floor(value * 1000 + 1e-9) / 10).toLocaleString('tr-TR')
}

function coverageTable() {
  const file = join(target, 'site/jacoco-merged/jacoco.xml')
  if (!existsSync(file)) return ['Birleşik kapsam raporu üretilemedi.']
  const xml = readFileSync(file, 'utf8')
  const pom = readFileSync(join(root, 'backend/pom.xml'), 'utf8')
  const minimum = name => Number(pom.match(new RegExp(`<${name}>([\\d.]+)</${name}>`))[1])
  const packageXml = name => xml.match(new RegExp(`<package name="com/casfms/${name}">.*?</package>`, 's'))?.[0] ?? ''

  const row = (label, part, lineMin, branchMin) =>
    `| ${label} | ${percent(ratio(part, 'LINE'))} | ${percent(lineMin)} | ${percent(ratio(part, 'BRANCH'))} | ${percent(branchMin)} |`
  const coreLine = minimum('jacoco.core.line.minimum')
  const coreBranch = minimum('jacoco.core.branch.minimum')
  return [
    '| Birleşik kapsam (unit + integration) | Satır | En az | Dal | En az |',
    '|---|---:|---:|---:|---:|',
    row('**Genel**', xml, minimum('jacoco.line.minimum'), null),
    row('`calc` paketi', packageXml('calc'), coreLine, coreBranch),
    row('`route` paketi', packageXml('route'), coreLine, coreBranch),
  ]
}

const NO_REPORT = 'Test raporu bulunamadı: testler başlamadan hata oluştu, job loguna bakın.'

function testTable(result) {
  if (!result) return [NO_REPORT]
  return [
    '| Test sayısı | Başarısız | Atlanan | Süre |',
    '|---:|---:|---:|---:|',
    `| ${result.tests} | ${result.failed} | ${result.skipped} | ${duration(result.seconds)} |`,
  ]
}

const isE2E = file => file.includes('.e2e.')

const stages = {
  unit: () => ['## 2. Unit testler', '', ...testTable(readTests('surefire-reports', () => true))],
  integration: () => {
    // Kapının sonucu, jacoco:check adımının kendi sonucudur; burada yeniden hesaplanmaz
    const gate = { success: '✅ Geçti', failure: '❌ Kaldı: kapsam sınırın altında' }[process.env.GATE_OUTCOME]
      ?? '⚪ Çalışmadı (önceki adım başarısız)'
    return [
      '## 3. Integration testler', '',
      ...testTable(readTests('failsafe-reports', f => !isE2E(f))), '',
      ...coverageTable(), '',
      `**Kalite kapısı:** ${gate}`,
    ]
  },
  e2e: () => ['## 4. E2E testler (Selenium)', '', ...testTable(readTests('failsafe-reports', isE2E))],
}

const stage = stages[process.argv[2]]
if (!stage) {
  console.error('Kullanım: node scripts/pipeline-ozet.mjs unit|integration|e2e')
  process.exit(1)
}
const markdown = stage().join('\n') + '\n'
if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, markdown)
console.log(markdown)
