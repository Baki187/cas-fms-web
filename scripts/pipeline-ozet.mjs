// Pipeline özet tabloları: test ve kapsam raporlarını okuyup GitHub'ın çalışma özetine Markdown tablo yazar.
// Çalıştırma (repo kökünde, ek bağımlılık yok): node scripts/pipeline-ozet.mjs unit|integration|e2e|ai-agent|teslim
// teslim: dört test türünün tek tablosu (raporlar/testler.md); teslim-paketi.ps1 çağırır.
// Yerelde GITHUB_STEP_SUMMARY tanımlı olmadığı için tablo ekrana yazılır.
import { appendFileSync, existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const target = join(root, 'backend/target')

// --- Test sonuçları: Surefire ve Failsafe'in sınıf başına yazdığı TEST-*.xml dosyaları ---
function readTests(folder, include, base = target) {
  const dir = join(base, folder)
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

// --- AI Agent: agent-report.json'dan; durum bilgisi pipeline adımlarından ortam değişkeniyle gelir ---
function agentLines() {
  const { AGENT_DURUM: state, AGENT_KOD: code, AGENT_PR: pr, AGENT_PR_SONUC: prOutcome } = process.env
  if (state === 'acik-pr') return [`Yeni test üretilmedi: açık PR var, önce incelenmeli: ${pr}`]
  if (state === 'agent-pr-birlesti') return [`Yeni test üretilmedi: bu push bir AI Agent PR'ının birleştirilmesi (${pr}).`]
  if (state !== 'calis') return ['Agent çalıştırılmadı: yalnızca `main` dalında (push veya elle) ve kendi testleri geçince çalışır.']

  const result = {
    0: '✅ Tamamlandı',
    2: "⚠️ Gemini'ye ulaşılamadı (kota, sunucu hatası veya zaman aşımı); aşama yine de geçer",
  }[code] ?? (code ? `❌ Hata (çıkış kodu ${code}), job loguna bakın` : '❌ Agent başlatılamadı, job loguna bakın')
  const file = join(root, 'agent/reports/agent-report.json')
  // Pipeline eski raporu agent'tan önce siler: dosya yoksa agent rapor yazamadan durmuştur
  if (!code || !existsSync(file)) return [`**Sonuç:** ${result}`]

  const report = JSON.parse(readFileSync(file, 'utf8'))
  const number = value => '%' + value.toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
  const change = (before, after, key) => `${number(before[key])} → ${after ? number(after[key]) : 'ölçülemedi'}`
  const row = (label, item) => `| ${label} | ${item.outcomeLabel ?? ''} | ${item.testCount} | ${item.separated} | `
    + `${change(item.coverageBefore, item.coverageAfter, 'linePercent')} | ${change(item.coverageBefore, item.coverageAfter, 'branchPercent')} |`
  const verify = { true: 'geçti', false: '❌ kaldı' }[report.verifyPassed] ?? 'test eklenmedi, atlandı'
  const prText = pr || (prOutcome === 'failure' ? '❌ açılamadı, job loguna bakın' : 'açılmadı')
  return [
    `**Sonuç:** ${result}`, '',
    '| Hedef | Sonuç | Eklenen metot | Ayrılan metot | Satır (önce → sonra) | Dal (önce → sonra) |',
    '|---|---|---:|---:|---|---|',
    ...report.targets.map(t => row(`\`${t.className.split('.').at(-1)}\``, { ...t, separated: t.separatedMethods.length })),
    row('**Genel**', { ...report, testCount: report.addedTests, separated: report.separatedTests }), '',
    `**Model:** ${report.model} · **\`mvnw verify\`:** ${verify} · **PR:** ${prText}`,
    ...(report.skipped.length === 0 ? [] : ['', 'Atlanan sınıflar:', '',
      ...report.skipped.map(s => `- \`${s.className}\`: ${s.reason}`)]),
  ]
}

// --- Teslim: dört test türü tek tabloda ---
// Pipeline her koşuda temiz makinede başlar; yerelde ise target/ klasöründe eski raporlar kalabilir.
// Bu yüzden yalnızca kaynağı duran test sınıfları sayılır, raporu olmayan veya kaynaktan eski sınıf varsa durulur.
function deliveryLines() {
  const kinds = [
    ['Unit (JUnit 5, Mockito)', 'backend', 'surefire-reports', n => n.endsWith('Test') && !n.endsWith('E2ETest'), 'cd backend; .\\mvnw.cmd verify'],
    ['Integration (Spring Boot + PostgreSQL)', 'backend', 'failsafe-reports', n => n.endsWith('IT'), 'cd backend; .\\mvnw.cmd verify'],
    ['E2E (Selenium)', 'backend', 'failsafe-reports', n => n.endsWith('E2ETest'), 'E2E ortamı açıkken: cd backend; .\\mvnw.cmd -Pe2e verify'],
    ["AI Agent'ın kendi testleri", 'agent', 'surefire-reports', n => n.endsWith('Test'), 'cd agent; .\\mvnw.cmd package'],
  ]
  const problems = []
  const rows = []
  const total = { tests: 0, failed: 0, skipped: 0, seconds: 0 }
  for (const [label, module, folder, isKind, command] of kinds) {
    const sources = join(root, module, 'src/test/java')
    const reports = new Map(readdirSync(sources, { recursive: true })
      .filter(f => f.endsWith('.java') && isKind(f.slice(0, -5)))
      .map(f => [`TEST-${f.slice(0, -5).replace(/[\\/]/g, '.')}.xml`, join(sources, f)]))
    const path = file => join(root, module, 'target', folder, file)
    const missing = [...reports].filter(([file, source]) =>
      !existsSync(path(file)) || statSync(path(file)).mtimeMs < statSync(source).mtimeMs).map(([file]) => file.slice(5, -4))
    if (missing.length > 0) {
      problems.push(`${label}: ${missing.length} sınıfın güncel raporu yok (${missing.slice(0, 3).join(', ')}${missing.length > 3 ? ', …' : ''}). Çalıştırın: ${command}`)
      continue
    }
    const result = readTests(folder, file => reports.has(file), join(root, module, 'target'))
    const latest = new Date(Math.max(...[...reports.keys()].map(file => statSync(path(file)).mtimeMs)))
    rows.push(`| ${label} | ${reports.size} | ${result.tests} | ${result.failed} | ${result.skipped} | ${duration(result.seconds)} | ${latest.toLocaleString('tr-TR', { dateStyle: 'short', timeStyle: 'short' })} |`)
    for (const key of Object.keys(total)) total[key] += result[key]
  }
  if (!existsSync(join(target, 'site/jacoco-merged/jacoco.xml'))) problems.push('Kapsam raporu yok. Çalıştırın: cd backend; .\\mvnw.cmd verify')
  if (problems.length > 0) {
    console.error(problems.join('\n'))
    process.exit(1)
  }
  return [
    '# Test ve kapsam özeti', '',
    'Sayılar Surefire, Failsafe ve JaCoCo raporlarından `scripts/pipeline-ozet.mjs` ile üretilmiştir; elle yazılmaz.', '',
    '| Test türü | Sınıf | Test | Başarısız | Atlanan | Süre | Çalıştırma |',
    '|---|---:|---:|---:|---:|---:|---|',
    ...rows,
    `| **Toplam** | | **${total.tests}** | **${total.failed}** | **${total.skipped}** | **${duration(total.seconds)}** | |`, '',
    "Unit testlere AI Agent'ın yazdığı testler (`com.casfms.aigen`) dahildir. Süre, test sınıflarının sürelerinin toplamıdır.", '',
    '## Kapsam', '',
    ...coverageTable(), '',
    '"En az" sütunları kalite kapısının sınırlarıdır; altında pipeline durur. Satır satır rapor: [kapsam/index.html](kapsam/index.html)',
  ]
}

const stages = {
  teslim: deliveryLines,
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
  'ai-agent': () => [
    '## 5. AI Agent testleri', '',
    "Agent'ın kendi testleri:", '',
    ...testTable(readTests('surefire-reports', () => true, join(root, 'agent/target'))), '',
    ...agentLines(),
  ],
}

const stage = stages[process.argv[2]]
if (!stage) {
  console.error('Kullanım: node scripts/pipeline-ozet.mjs unit|integration|e2e|ai-agent|teslim')
  process.exit(1)
}
const markdown = stage().join('\n') + '\n'
if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, markdown)
console.log(markdown)
