// Viewport check through Chrome DevTools Protocol device emulation.
//
//   node scripts/check-viewport.mjs <outDir> <width> <url> [url...]
//   e.g. node scripts/check-viewport.mjs target/viewport 375 http://localhost:3000/empresas
//
// Headless Chrome cannot shrink its window below ~500px, so narrow layouts are verified with
// device emulation. For each URL it saves a screenshot and fails when the page scrolls
// horizontally (documentElement.scrollWidth > width). Set CHROME_PATH if Chrome is elsewhere.
import { spawn } from 'node:child_process'
import { mkdirSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const [outDir, widthArg, ...urls] = process.argv.slice(2)
const width = Number(widthArg)
mkdirSync(outDir, { recursive: true })
const chromePath = process.env.CHROME_PATH ?? (process.platform === 'win32'
  ? 'C:/Program Files/Google/Chrome/Application/chrome.exe'
  : process.platform === 'darwin' ? '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome' : 'google-chrome')
const port = 9333
const profile = mkdtempSync(join(tmpdir(), 'cdp-profile-'))
const chrome = spawn(chromePath, ['--headless=new', '--disable-gpu', `--remote-debugging-port=${port}`, `--user-data-dir=${profile}`, 'about:blank'], { stdio: 'ignore' })
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

async function target() {
  for (let i = 0; i < 50; i++) {
    try {
      const targets = await (await fetch(`http://127.0.0.1:${port}/json`)).json()
      const page = targets.find((t) => t.type === 'page')
      if (page) return page.webSocketDebuggerUrl
    } catch {}
    await sleep(200)
  }
  throw new Error('Chrome DevTools endpoint not available')
}

let failures = 0
try {
  const ws = new WebSocket(await target())
  await new Promise((resolve) => ws.addEventListener('open', resolve, { once: true }))
  let nextId = 0
  const pending = new Map()
  ws.addEventListener('message', (event) => {
    const message = JSON.parse(event.data)
    if (message.id && pending.has(message.id)) {
      pending.get(message.id)(message)
      pending.delete(message.id)
    }
  })
  const send = (method, params = {}) =>
    new Promise((resolve) => {
      const id = ++nextId
      pending.set(id, resolve)
      ws.send(JSON.stringify({ id, method, params }))
    })

  await send('Page.enable')
  await send('Emulation.setDeviceMetricsOverride', { width, height: 812, deviceScaleFactor: 1, mobile: true })
  for (const url of urls) {
    await send('Page.navigate', { url })
    await sleep(3500)
    const metrics = await send('Runtime.evaluate', {
      expression: 'JSON.stringify({inner: innerWidth, scroll: document.documentElement.scrollWidth})',
      returnByValue: true,
    })
    const { inner, scroll } = JSON.parse(metrics.result.result.value)
    const shot = await send('Page.captureScreenshot', { format: 'png' })
    const name = url.replace(/^https?:\/\/[^/]+\//, '').replace(/[/?=&]/g, '-') || 'home'
    writeFileSync(join(outDir, `viewport-${width}-${name}.png`), Buffer.from(shot.result.data, 'base64'))
    const ok = inner === width && scroll <= width
    if (!ok) failures++
    console.log(`${ok ? 'PASS' : 'FAIL'} ${url} viewport=${inner} scrollWidth=${scroll}`)
  }
  ws.close()
} finally {
  chrome.kill()
}
process.exit(failures ? 1 : 0)
